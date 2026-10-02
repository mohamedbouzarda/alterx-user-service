package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("AssignRoleHandler")
class AssignRoleHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private AssignRoleHandler     sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID           USER_ID          = UUID.randomUUID();
    private static final UserRole       ROLE             = UserRole.CHANGE_LEAD;
    private static final ExternalAuthId EXTERNAL_AUTH_ID =
            ExternalAuthId.of(UUID.randomUUID().toString());

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    @BeforeEach
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        sut = new AssignRoleHandler(userRepository, identityProviderPort, eventPublisher);
    }

    private AssignRoleCommand validCommand() {
        return new AssignRoleCommand(USER_ID, Set.of(ROLE));
    }

    private User reconstituteUser(UserStatus status, Set<UserRole> roles) {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                status,
                roles,
                Instant.now(), null, null, null
        );
    }

    // =========================================================================
    // Happy path — user ACTIVE, ne possède pas encore le rôle
    // =========================================================================

    @Nested
    @DisplayName("When the user exists, is ACTIVE, and does not hold the role")
    class WhenUserIsActiveAndRoleNotAssigned {

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE, Set.of())));
        }

        @Test
        @DisplayName("should save the aggregate once after assigning the role")
        void should_save_aggregate_once_when_role_is_assigned() {
            sut.handle(validCommand());

            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should call assignRole on the identity provider with the correct ExternalAuthId and role")
        void should_call_assign_role_on_identity_provider_with_correct_arguments() {
            sut.handle(validCommand());

            verify(identityProviderPort).assignRole(EXTERNAL_AUTH_ID, ROLE);
        }

        @Test
        @DisplayName("should publish at least one domain event — RoleAssignedEvent raised by the aggregate")
        void should_publish_at_least_one_domain_event_when_role_is_assigned() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(validCommand());

            verify(eventPublisher).publishAll(captor.capture());
            assertThat(captor.getValue()).isNotEmpty();
        }

        @Test
        @DisplayName("should persist the aggregate before syncing the role to the identity provider")
        void should_persist_before_syncing_role_to_identity_provider() {
            sut.handle(validCommand());

            InOrder order = inOrder(userRepository, identityProviderPort);
            order.verify(userRepository).save(any(User.class));
            order.verify(identityProviderPort).assignRole(any(), any());
        }
    }

    // =========================================================================
    // Multiple roles in one request — the actual feature under test here
    // =========================================================================

    @Nested
    @DisplayName("When the command carries multiple compatible roles")
    class WhenAssigningMultipleRoles {

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE, Set.of())));
        }

        @Test
        @DisplayName("should save the aggregate exactly once regardless of how many roles are assigned")
        void should_save_aggregate_once_for_multiple_roles() {
            sut.handle(new AssignRoleCommand(USER_ID, Set.of(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD)));

            verify(userRepository, times(1)).save(any(User.class));
        }

        @Test
        @DisplayName("should call the identity provider once per assigned role")
        void should_call_identity_provider_once_per_role() {
            sut.handle(new AssignRoleCommand(USER_ID, Set.of(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD)));

            verify(identityProviderPort).assignRole(EXTERNAL_AUTH_ID, UserRole.CHANGE_LEAD);
            verify(identityProviderPort).assignRole(EXTERNAL_AUTH_ID, UserRole.TEAM_LEAD);
        }

        @Test
        @DisplayName("should publish one domain event per assigned role in a single publishAll call")
        void should_publish_one_event_per_role_in_a_single_call() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(new AssignRoleCommand(USER_ID, Set.of(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD)));

            verify(eventPublisher, times(1)).publishAll(captor.capture());
            assertThat(captor.getValue()).hasSize(2);
        }

        @Test
        @DisplayName("should assign nothing when one of the requested roles combines ADMIN with another role")
        void should_assign_nothing_when_one_role_violates_admin_exclusivity() {
            AssignRoleCommand command = new AssignRoleCommand(
                    USER_ID, new LinkedHashSet<>(List.of(UserRole.ADMIN, UserRole.TEAM_LEAD)));

            assertThatThrownBy(() -> sut.handle(command))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);

            verify(userRepository, never()).save(any());
            verify(identityProviderPort, never()).assignRole(any(), any());
            verify(eventPublisher, never()).publishAll(any());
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

        @Test
        @DisplayName("should throw ResourceNotFoundException when the user does not exist")
        void should_throw_resource_not_found_exception_when_user_does_not_exist() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should never save when the user does not exist")
        void should_never_save_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the user does not exist")
        void should_never_call_identity_provider_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(identityProviderPort, never()).assignRole(any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user does not exist")
        void should_never_publish_events_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // User already holds the role
    // =========================================================================

    @Nested
    @DisplayName("When the user already holds the role")
    class WhenUserAlreadyHoldsTheRole {

        @BeforeEach
        void stubFindByIdWithRoleAlreadyAssigned() {
            // Reconstitute user with ROLE already in the roles set
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE, Set.of(ROLE))));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when the user already holds the role")
        void should_throw_invalid_state_transition_exception_when_role_already_assigned() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);
        }

        @Test
        @DisplayName("should never save when the user already holds the role")
        void should_never_save_when_role_already_assigned() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the user already holds the role")
        void should_never_call_identity_provider_when_role_already_assigned() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(identityProviderPort, never()).assignRole(any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user already holds the role")
        void should_never_publish_events_when_role_already_assigned() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // ADMIN exclusivity — domain rejects combining ADMIN with another role
    // =========================================================================

    @Nested
    @DisplayName("When granting ADMIN would combine it with another role")
    class WhenGrantingAdminWouldCombineRoles {

        @BeforeEach
        void stubFindByIdWithAnotherRoleAlreadyAssigned() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE, Set.of(UserRole.CHANGE_LEAD))));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when granting ADMIN to a user who already holds another role")
        void should_throw_when_granting_admin_while_holding_another_role() {
            AssignRoleCommand command = new AssignRoleCommand(USER_ID, Set.of(UserRole.ADMIN));

            assertThatThrownBy(() -> sut.handle(command))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("ADMIN is exclusive");
        }

        @Test
        @DisplayName("should never save when granting ADMIN would combine roles")
        void should_never_save_when_granting_admin_would_combine_roles() {
            AssignRoleCommand command = new AssignRoleCommand(USER_ID, Set.of(UserRole.ADMIN));

            try { sut.handle(command); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when granting ADMIN would combine roles")
        void should_never_call_identity_provider_when_granting_admin_would_combine_roles() {
            AssignRoleCommand command = new AssignRoleCommand(USER_ID, Set.of(UserRole.ADMIN));

            try { sut.handle(command); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(identityProviderPort, never()).assignRole(any(), any());
        }
    }

    // =========================================================================
    // User is INACTIVE — domain rejects role assignment
    // =========================================================================

    @Nested
    @DisplayName("When the user is INACTIVE")
    class WhenUserIsInactive {

        @BeforeEach
        void stubFindByIdWithInactiveUser() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.INACTIVE, Set.of())));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when the user is INACTIVE")
        void should_throw_invalid_state_transition_exception_when_user_is_inactive() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);
        }

        @Test
        @DisplayName("should never save when the user is INACTIVE")
        void should_never_save_when_user_is_inactive() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the user is INACTIVE")
        void should_never_call_identity_provider_when_user_is_inactive() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(identityProviderPort, never()).assignRole(any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user is INACTIVE")
        void should_never_publish_events_when_user_is_inactive() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }
}