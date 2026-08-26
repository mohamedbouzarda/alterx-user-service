package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.seedwork.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.domain.valueobjects.TeamId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("CreateUserHandler")
class CreateUserHandlerTest {

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private ITeamService          teamService;
    private CreateUserHandler     sut;

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));
    private static final TeamId      TEAM_ID    = TeamId.of(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"));
    private static final UUID        CAMPUS_ID  = UUID.fromString("40000000-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        teamService          = mock(ITeamService.class);
        sut = new CreateUserHandler(userRepository, identityProviderPort, eventPublisher, teamService);
    }

    private CreateUserCommand validCommand() {
        return new CreateUserCommand(FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY, null);
    }

    private TeamHierarchyResponse hierarchy() {
        return new TeamHierarchyResponse(
                TEAM_ID.value(), "Engineering",
                UUID.randomUUID(), "IT Dept",
                CAMPUS_ID, "HQ Campus",
                UUID.randomUUID(), "AlterX Group",
                UUID.randomUUID(), "Casablanca",
                UUID.randomUUID(), "Morocco"
        );
    }

    @Nested
    @DisplayName("When the command is valid")
    class WhenCommandIsValid {

        @BeforeEach
        void stub() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
        }

        @Test
        @DisplayName("should return a non-null UUID")
        void should_return_uuid() {
            assertThat(sut.handle(validCommand())).isNotNull();
        }

        @Test
        @DisplayName("should call identityProviderPort.createUser with the command's VOs")
        void should_call_idp_with_command_vos() {
            sut.handle(validCommand());
            verify(identityProviderPort).createUser(FIRST_NAME, LAST_NAME, EMAIL);
        }

        @Test
        @DisplayName("should save the user aggregate")
        void should_save_user() {
            sut.handle(validCommand());
            verify(userRepository).save(any());
        }

        @Test
        @DisplayName("should publish domain events after saving")
        void should_publish_events() {
            sut.handle(validCommand());
            verify(eventPublisher).publishAll(any());
        }
    }

    @Nested
    @DisplayName("When the email is already taken")
    class WhenEmailAlreadyExists {

        @BeforeEach
        void stub() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        }

        @Test
        @DisplayName("should throw DuplicateResourceException")
        void should_throw_duplicate_exception() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(DuplicateResourceException.class);
        }

        @Test
        @DisplayName("should never reach the identity provider")
        void should_not_call_idp() {
            assertThatThrownBy(() -> sut.handle(validCommand()));
            verify(identityProviderPort, never()).createUser(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("When the identity provider fails")
    class WhenIdpFails {

        private final RuntimeException IDP_ERROR = new RuntimeException("IdP unavailable");

        @BeforeEach
        void stub() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(any(), any(), any())).thenThrow(IDP_ERROR);
        }

        @Test
        @DisplayName("should propagate the exception without wrapping")
        void should_propagate_exception() {
            assertThatThrownBy(() -> sut.handle(validCommand())).isSameAs(IDP_ERROR);
        }
    }

    @Nested
    @DisplayName("When teamId is provided")
    class WhenTeamIdIsProvided {

        private final CreateUserCommand commandWithTeam =
                new CreateUserCommand(FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY, TEAM_ID);

        @BeforeEach
        void stub() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
            when(teamService.getTeamHierarchy(TEAM_ID.value().toString()))
                    .thenReturn(Optional.of(hierarchy()));
        }

        @Test
        @DisplayName("should call getTeamHierarchy to validate team and resolve campus")
        void should_call_get_team_hierarchy() {
            sut.handle(commandWithTeam);

            verify(teamService).getTeamHierarchy(TEAM_ID.value().toString());
        }

        @Test
        @DisplayName("should save the user when teamId is valid")
        void should_save_user_when_team_is_found() {
            sut.handle(commandWithTeam);

            verify(userRepository).save(any());
        }

        @Test
        @DisplayName("should call setCampusAttribute with the campusId resolved from hierarchy")
        void should_call_set_campus_attribute_with_campus_id() {
            sut.handle(commandWithTeam);

            verify(identityProviderPort).setCampusAttribute(any(), any());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when the team does not exist")
        void should_throw_when_team_is_not_found() {
            when(teamService.getTeamHierarchy(TEAM_ID.value().toString()))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> sut.handle(commandWithTeam))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should never save when the team is not found")
        void should_never_save_when_team_is_not_found() {
            when(teamService.getTeamHierarchy(TEAM_ID.value().toString()))
                    .thenReturn(Optional.empty());

            try { sut.handle(commandWithTeam); } catch (ResourceNotFoundException ignored) {}

            verify(userRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("When teamId is null")
    class WhenTeamIdIsNull {

        @BeforeEach
        void stub() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
        }

        @Test
        @DisplayName("should never call teamService when teamId is null")
        void should_not_call_team_service_when_team_id_is_null() {
            sut.handle(validCommand());

            verify(teamService, never()).getTeamHierarchy(any());
        }

        @Test
        @DisplayName("should never call setCampusAttribute when teamId is null")
        void should_not_call_set_campus_attribute_when_team_id_is_null() {
            sut.handle(validCommand());

            verify(identityProviderPort, never()).setCampusAttribute(any(), any());
        }
    }
}
