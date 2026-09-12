package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserStatus;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("UpdateUserHandler")
class UpdateUserHandlerTest {

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private ITeamService          teamService;
    private UpdateUserHandler     sut;

    private static final UUID           USER_ID          = UUID.randomUUID();
    private static final ExternalAuthId EXTERNAL_AUTH_ID =
            ExternalAuthId.of(UUID.randomUUID().toString());
    private static final TeamId         TEAM_ID          =
            TeamId.of(UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"));
    private static final UUID           CAMPUS_ID        =
            UUID.fromString("40000000-0000-0000-0000-000000000001");

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    private static final FirstName   NEW_FIRST_NAME = FirstName.of("Nadia");
    private static final LastName    NEW_LAST_NAME  = LastName.of("Benali");
    private static final PhoneNumber NEW_PHONE      = PhoneNumber.of("+212700000001");
    private static final Birthday    NEW_BIRTHDAY   = Birthday.of(LocalDate.of(1998, 3, 20));

    @BeforeEach
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        teamService          = mock(ITeamService.class);
        sut = new UpdateUserHandler(userRepository, identityProviderPort, eventPublisher, teamService);
    }

    private User reconstituteActiveUser() {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE,
                Set.of(),
                Instant.now(),
                null, null, null
        );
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

    // =========================================================================
    // All fields provided — name change triggers IdP sync
    // =========================================================================

    @Nested
    @DisplayName("When all fields are provided — name change triggers IdP sync")
    class WhenAllFieldsAreProvided {

        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID,
                NEW_FIRST_NAME, NEW_LAST_NAME, null, NEW_PHONE, NEW_BIRTHDAY, null
        );

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should save the aggregate once after applying all changes")
        void should_save_aggregate_once_when_all_fields_are_provided() {
            sut.handle(command);

            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should sync the updated name to the identity provider")
        void should_sync_name_to_identity_provider_when_name_fields_are_provided() {
            sut.handle(command);

            verify(identityProviderPort).updateProfile(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should call updateProfile on IdP with the ExternalAuthId and updated name values")
        void should_call_update_profile_with_correct_arguments_when_all_fields_are_provided() {
            sut.handle(command);

            verify(identityProviderPort).updateProfile(EXTERNAL_AUTH_ID, NEW_FIRST_NAME, NEW_LAST_NAME, null);
        }

        @Test
        @DisplayName("should publish domain events after saving")
        void should_publish_domain_events_when_all_fields_are_provided() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(command);

            verify(eventPublisher).publishAll(captor.capture());
            assertThat(captor.getValue()).isNotEmpty();
        }

        @Test
        @DisplayName("should persist the aggregate before syncing to the identity provider")
        void should_persist_before_syncing_to_identity_provider_when_all_fields_are_provided() {
            sut.handle(command);

            InOrder order = inOrder(userRepository, identityProviderPort);
            order.verify(userRepository).save(any(User.class));
            order.verify(identityProviderPort).updateProfile(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should never call setCampusAttribute when teamId is null")
        void should_not_call_set_campus_attribute_when_team_id_is_null() {
            sut.handle(command);

            verify(identityProviderPort, never()).setCampusAttribute(any(), any());
        }
    }

    // =========================================================================
    // Only phone and birthday — no name change, no IdP name sync
    // =========================================================================

    @Nested
    @DisplayName("When only phone and birthday are provided — no name change, no IdP sync")
    class WhenOnlyNonNameFieldsAreProvided {

        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID,
                null, null, null, NEW_PHONE, NEW_BIRTHDAY, null
        );

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should save the aggregate once after applying non-name changes")
        void should_save_aggregate_when_only_phone_and_birthday_are_provided() {
            sut.handle(command);

            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should never call the identity provider when no name field is provided")
        void should_never_call_identity_provider_when_no_name_field_is_provided() {
            sut.handle(command);

            verify(identityProviderPort, never()).updateProfile(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should still publish domain events even when the IdP is not called")
        void should_still_publish_domain_events_when_only_non_name_fields_are_provided() {
            sut.handle(command);

            verify(eventPublisher).publishAll(any());
        }
    }

    // =========================================================================
    // Only firstName — partial name change still triggers IdP sync
    // =========================================================================

    @Nested
    @DisplayName("When only firstName is provided — partial name change still triggers IdP sync")
    class WhenOnlyFirstNameIsProvided {

        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID,
                NEW_FIRST_NAME, null, null, null, null, null
        );

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should call the identity provider when only firstName is provided")
        void should_call_identity_provider_when_only_first_name_is_provided() {
            sut.handle(command);

            verify(identityProviderPort).updateProfile(EXTERNAL_AUTH_ID, NEW_FIRST_NAME, LAST_NAME, null);
        }

        @Test
        @DisplayName("should save and publish events when only firstName is provided")
        void should_save_and_publish_events_when_only_first_name_is_provided() {
            sut.handle(command);

            verify(userRepository).save(any(User.class));
            verify(eventPublisher).publishAll(any());
        }
    }

    // =========================================================================
    // User not found
    // =========================================================================

    @Nested
    @DisplayName("When the user does not exist")
    class WhenUserIsNotFound {

        @BeforeEach
        void stubFindByIdEmpty() {
            when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());
        }

        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID,
                NEW_FIRST_NAME, NEW_LAST_NAME, null, NEW_PHONE, NEW_BIRTHDAY, null
        );

        @Test
        @DisplayName("should throw ResourceNotFoundException when the user does not exist")
        void should_throw_resource_not_found_exception_when_user_does_not_exist() {
            assertThatThrownBy(() -> sut.handle(command))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should never save when the user does not exist")
        void should_never_save_when_user_does_not_exist() {
            try { sut.handle(command); } catch (ResourceNotFoundException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the user does not exist")
        void should_never_call_identity_provider_when_user_does_not_exist() {
            try { sut.handle(command); } catch (ResourceNotFoundException ignored) {}

            verify(identityProviderPort, never()).updateProfile(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user does not exist")
        void should_never_publish_events_when_user_does_not_exist() {
            try { sut.handle(command); } catch (ResourceNotFoundException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // teamId provided — hierarchy resolved and campus synced
    // =========================================================================

    @Nested
    @DisplayName("When teamId is provided")
    class WhenTeamIdIsProvided {

        private final UpdateUserCommand commandWithTeam = new UpdateUserCommand(
                USER_ID,
                NEW_FIRST_NAME, NEW_LAST_NAME, null, NEW_PHONE, NEW_BIRTHDAY, TEAM_ID
        );

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should call getTeamHierarchy to validate team and resolve campus")
        void should_call_get_team_hierarchy_when_team_id_is_provided() {
            when(teamService.getTeamHierarchy(TEAM_ID.value().toString()))
                    .thenReturn(Optional.of(hierarchy()));

            sut.handle(commandWithTeam);

            verify(teamService).getTeamHierarchy(TEAM_ID.value().toString());
        }

        @Test
        @DisplayName("should call setCampusAttribute with the campusId resolved from hierarchy")
        void should_call_set_campus_attribute_with_resolved_campus_id() {
            when(teamService.getTeamHierarchy(TEAM_ID.value().toString()))
                    .thenReturn(Optional.of(hierarchy()));

            sut.handle(commandWithTeam);

            verify(identityProviderPort).setCampusAttribute(EXTERNAL_AUTH_ID, CAMPUS_ID);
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

    // =========================================================================
    // teamId null — no team service call, no campus sync
    // =========================================================================

    @Nested
    @DisplayName("When teamId is null — no team service call, no campus sync")
    class WhenTeamIdIsNull {

        private final UpdateUserCommand commandNoTeam = new UpdateUserCommand(
                USER_ID,
                NEW_FIRST_NAME, NEW_LAST_NAME, null, NEW_PHONE, NEW_BIRTHDAY, null
        );

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should never call teamService when teamId is null")
        void should_not_call_team_service_when_team_id_is_null() {
            sut.handle(commandNoTeam);

            verify(teamService, never()).getTeamHierarchy(any());
        }

        @Test
        @DisplayName("should never call setCampusAttribute when teamId is null")
        void should_not_call_set_campus_attribute_when_team_id_is_null() {
            sut.handle(commandNoTeam);

            verify(identityProviderPort, never()).setCampusAttribute(any(), any());
        }
    }

    // =========================================================================
    // Email change
    // =========================================================================

    @Nested
    @DisplayName("When the email is changed")
    class WhenEmailChanges {

        private static final Email NEW_EMAIL = Email.of("nadia.benali@dxc.com");

        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID, null, null, NEW_EMAIL, null, null, null
        );

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should reject with DuplicateResourceException when the new email is already taken")
        void should_reject_when_email_taken() {
            when(userRepository.existsByEmail(NEW_EMAIL)).thenReturn(true);

            assertThatThrownBy(() -> sut.handle(command))
                    .isInstanceOf(DuplicateResourceException.class);

            verify(userRepository, never()).save(any());
            verify(identityProviderPort, never()).updateProfile(any(), any(), any(), any());
            verify(identityProviderPort, never()).sendEmailVerification(any());
        }

        @Test
        @DisplayName("should sync the new email to the identity provider and send a verification email")
        void should_sync_email_and_send_verification() {
            when(userRepository.existsByEmail(NEW_EMAIL)).thenReturn(false);

            sut.handle(command);

            verify(userRepository).save(any(User.class));
            verify(identityProviderPort).updateProfile(EXTERNAL_AUTH_ID, null, null, NEW_EMAIL);
            verify(identityProviderPort).sendEmailVerification(EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should be a no-op for the email when it equals the current one")
        void should_ignore_unchanged_email() {
            UpdateUserCommand sameEmail = new UpdateUserCommand(
                    USER_ID, null, null, EMAIL, null, null, null
            );

            sut.handle(sameEmail);

            verify(userRepository, never()).existsByEmail(any());
            verify(identityProviderPort, never()).sendEmailVerification(any());
        }
    }
}
