package org.dxc.userservice.user.features.commands.delete_user.application;

import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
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

@DisplayName("DeleteUserHandler")
class DeleteUserHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository     userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher     eventPublisher;
    private DeleteUserHandler   sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID           USER_ID          = UUID.randomUUID();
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
        sut = new DeleteUserHandler(userRepository, identityProviderPort, eventPublisher);
    }

    private DeleteUserCommand validCommand() {
        return new DeleteUserCommand(USER_ID, null);
    }

    private User reconstituteUser(UserStatus status) {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                status,
                Set.of(),
                Instant.now(), null, null, null
        );
    }

    // =========================================================================
    // Happy path — ACTIVE user
    // =========================================================================

    @Nested
    @DisplayName("When the user exists and is ACTIVE")
    class WhenUserIsActive {

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.ACTIVE)));
        }

        @Test
        @DisplayName("should save the aggregate once after soft-deleting it")
        void should_save_aggregate_once_when_user_is_active() {
            sut.handle(validCommand());

            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should call deleteUser on the identity provider with the user's ExternalAuthId")
        void should_call_delete_user_with_correct_external_auth_id_when_user_is_active() {
            sut.handle(validCommand());

            verify(identityProviderPort).disableUser(EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should publish at least one domain event — UserDeletedEvent raised by the aggregate")
        void should_publish_at_least_one_domain_event_when_user_is_active() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(validCommand());

            verify(eventPublisher).publishAll(captor.capture());
            assertThat(captor.getValue()).isNotEmpty();
        }

        @Test
        @DisplayName("should persist the aggregate before calling the identity provider")
        void should_persist_before_deleting_in_identity_provider_when_user_is_active() {
            sut.handle(validCommand());

            InOrder order = inOrder(userRepository, identityProviderPort);
            order.verify(userRepository).save(any(User.class));
            order.verify(identityProviderPort).disableUser(any());
        }
    }

    // =========================================================================
    // Happy path — INACTIVE user (also deletable)
    // =========================================================================

    @Nested
    @DisplayName("When the user exists and is INACTIVE")
    class WhenUserIsInactive {

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.INACTIVE)));
        }

        @Test
        @DisplayName("should save and call deleteUser when user is INACTIVE")
        void should_save_and_delete_in_idp_when_user_is_inactive() {
            sut.handle(validCommand());

            verify(userRepository).save(any(User.class));
            verify(identityProviderPort).disableUser(EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should publish domain events when user is INACTIVE")
        void should_publish_events_when_user_is_inactive() {
            sut.handle(validCommand());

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

            verify(identityProviderPort, never()).disableUser(any());
        }

        @Test
        @DisplayName("should never publish events when the user does not exist")
        void should_never_publish_events_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // User already DELETED
    // =========================================================================

    @Nested
    @DisplayName("When the user is already DELETED")
    class WhenUserIsAlreadyDeleted {

        @BeforeEach
        void stubFindByIdWithDeletedUser() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.DELETED)));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when the user is already DELETED")
        void should_throw_invalid_state_transition_exception_when_user_is_already_deleted() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);
        }

        @Test
        @DisplayName("should never save when the user is already DELETED")
        void should_never_save_when_user_is_already_deleted() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the user is already DELETED")
        void should_never_call_identity_provider_when_user_is_already_deleted() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(identityProviderPort, never()).disableUser(any());
        }

        @Test
        @DisplayName("should never publish events when the user is already DELETED")
        void should_never_publish_events_when_user_is_already_deleted() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // Self-delete guard — the authenticated caller can never delete themselves
    // =========================================================================

    @Nested
    @DisplayName("When the caller tries to delete their own account")
    class WhenCallerTargetsThemselves {

        @Test
        @DisplayName("should throw BadRequestException when userId equals callerId")
        void should_throw_bad_request_exception_when_target_is_the_caller() {
            DeleteUserCommand command = new DeleteUserCommand(USER_ID, USER_ID);

            assertThatThrownBy(() -> sut.handle(command))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("should never look up the target user when self-deletion is attempted")
        void should_never_look_up_user_when_self_deletion_is_attempted() {
            DeleteUserCommand command = new DeleteUserCommand(USER_ID, USER_ID);

            try { sut.handle(command); } catch (BadRequestException ignored) {}

            verify(userRepository, never()).findById(any());
        }

        @Test
        @DisplayName("should never save, disable in the identity provider, or publish events when self-deletion is attempted")
        void should_never_mutate_or_publish_when_self_deletion_is_attempted() {
            DeleteUserCommand command = new DeleteUserCommand(USER_ID, USER_ID);

            try { sut.handle(command); } catch (BadRequestException ignored) {}

            verify(userRepository, never()).save(any());
            verify(identityProviderPort, never()).disableUser(any());
            verify(eventPublisher, never()).publishAll(any());
        }
    }
}