package org.dxc.userservice.user.features.commands.restore_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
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
import org.mockito.InOrder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("RestoreUserHandler")
class RestoreUserHandlerTest {

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private RestoreUserHandler    sut;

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
        sut = new RestoreUserHandler(userRepository, identityProviderPort);
    }

    private RestoreUserCommand validCommand() {
        return new RestoreUserCommand(USER_ID);
    }

    private User reconstituteDeletedUser() {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.INACTIVE,
                Set.of(),
                Instant.now(), null, Instant.now(), null
        );
    }

    @Nested
    @DisplayName("When the deleted user exists")
    class WhenDeletedUserExists {

        @BeforeEach
        void stubFindDeletedById() {
            when(userRepository.findDeletedById(USER_ID))
                    .thenReturn(Optional.of(reconstituteDeletedUser()));
        }

        @Test
        @DisplayName("should save the aggregate once after restoring it")
        void should_save_aggregate_once() {
            sut.handle(validCommand());

            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should call enableUser on the identity provider with the user's ExternalAuthId")
        void should_call_enable_user_with_correct_external_auth_id() {
            sut.handle(validCommand());

            verify(identityProviderPort).enableUser(EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should persist the aggregate before calling the identity provider")
        void should_persist_before_enabling_in_identity_provider() {
            sut.handle(validCommand());

            InOrder order = inOrder(userRepository, identityProviderPort);
            order.verify(userRepository).save(any(User.class));
            order.verify(identityProviderPort).enableUser(any());
        }
    }

    @Nested
    @DisplayName("When the deleted user does not exist")
    class WhenDeletedUserIsNotFound {

        @BeforeEach
        void stubFindDeletedByIdEmpty() {
            when(userRepository.findDeletedById(USER_ID)).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException")
        void should_throw_resource_not_found_exception() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should never save when the deleted user does not exist")
        void should_never_save() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the deleted user does not exist")
        void should_never_call_identity_provider() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(identityProviderPort, never()).enableUser(any());
        }
    }

    @Nested
    @DisplayName("When the user aggregate rejects the restore transition")
    class WhenUserIsNotActuallyDeleted {

        private User notDeletedUser() {
            return User.reconstitute(
                    USER_ID,
                    EXTERNAL_AUTH_ID,
                    FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE,
                    Set.of(),
                    Instant.now(), null, null, null
            );
        }

        @BeforeEach
        void stubFindDeletedByIdWithNonDeletedUser() {
            when(userRepository.findDeletedById(USER_ID))
                    .thenReturn(Optional.of(notDeletedUser()));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException")
        void should_throw_invalid_state_transition_exception() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);
        }

        @Test
        @DisplayName("should never save when the restore transition is rejected")
        void should_never_save() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never call the identity provider when the restore transition is rejected")
        void should_never_call_identity_provider() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(identityProviderPort, never()).enableUser(any());
        }
    }
}
