package org.dxc.userservice.user.features.commands.revoke_role.application;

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

@DisplayName("RevokeRoleHandler")
class RevokeRoleHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private RevokeRoleHandler     sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID           USER_ID          = UUID.randomUUID();
    private static final UUID           REQUESTER_ID     = UUID.randomUUID();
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
        sut = new RevokeRoleHandler(userRepository, identityProviderPort, eventPublisher);
    }

    private RevokeRoleCommand validCommand() {
        return new RevokeRoleCommand(USER_ID, ROLE, REQUESTER_ID);
    }

    private User reconstituteUser(UserStatus status, Set<UserRole> roles) {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                status,
                roles,
                Instant.now()
        );
    }

    // =========================================================================
    // Happy path — user ACTIVE et possède le rôle
    // =========================================================================

    @Nested
    @DisplayName("When the user exists, is ACTIVE, and holds the role")
    class WhenUserIsActiveAndHoldsTheRole {

        @BeforeEach
        void stubFindById() {
            // User already holds ROLE — revokeRole() will succeed
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE, Set.of(ROLE))));
        }

        @Test
        @DisplayName("should save the aggregate once after revoking the role")
        void should_save_aggregate_once_when_role_is_revoked() {
            sut.handle(validCommand());

            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should call revokeRole on the identity provider with the correct ExternalAuthId and role")
        void should_call_revoke_role_on_identity_provider_with_correct_arguments() {
            sut.handle(validCommand());

            verify(identityProviderPort).revokeRole(EXTERNAL_AUTH_ID, ROLE);
        }

        @Test
        @DisplayName("should publish at least one domain event — RoleRevokedEvent raised by the aggregate")
        void should_publish_at_least_one_domain_event_when_role_is_revoked() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(validCommand());

            verify(eventPublisher).publishAll(captor.capture());
            assertThat(captor.getValue()).isNotEmpty();
        }

        @Test
        @DisplayName("should persist the aggregate before syncing the revocation to the identity provider")
        void should_persist_before_syncing_revocation_to_identity_provider() {
            sut.handle(validCommand());

            InOrder order = inOrder(userRepository, identityProviderPort);
            order.verify(userRepository).save(any(User.class));
            order.verify(identityProviderPort).revokeRole(any(), any());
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

            verify(identityProviderPort, never()).revokeRole(any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user does not exist")
        void should_never_publish_events_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // User does not hold the role
    // =========================================================================

    @Nested
    @DisplayName("When the user does not hold the role")
    class WhenUserDoesNotHoldTheRole {

        @BeforeEach
        void stubFindByIdWithoutRole() {
            // User has no roles at all — revokeRole() will throw
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE, Set.of())));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when the user does not hold the role")
        void should_throw_invalid_state_transition_exception_when_user_does_not_hold_the_role() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);
        }

        @Test
        @DisplayName("should never save when the user does not hold the role")
        void should_never_save_when_user_does_not_hold_the_role() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the user does not hold the role")
        void should_never_call_identity_provider_when_user_does_not_hold_the_role() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(identityProviderPort, never()).revokeRole(any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user does not hold the role")
        void should_never_publish_events_when_user_does_not_hold_the_role() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }
}