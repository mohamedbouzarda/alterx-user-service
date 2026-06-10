package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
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

import java.time.LocalDate;
import java.util.List;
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

@DisplayName("CreateUserHandler")
class CreateUserHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private CreateUserHandler     sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID        REQUESTER_ID  = UUID.randomUUID();
    private static final FirstName   FIRST_NAME    = FirstName.of("Fatima");
    private static final LastName    LAST_NAME     = LastName.of("Zahrae");
    private static final Email       EMAIL         = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE         = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY      = Birthday.of(LocalDate.of(1995, 6, 15));
    private static final String      KEYCLOAK_ID   = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        sut = new CreateUserHandler(userRepository, identityProviderPort, eventPublisher);
    }

    private CreateUserCommand validCommand() {
        return new CreateUserCommand(
                REQUESTER_ID,
                FIRST_NAME,
                LAST_NAME,
                EMAIL,
                PHONE,
                BIRTHDAY
        );
    }

    // =========================================================================
    // Happy path
    // =========================================================================

    @Nested
    @DisplayName("When the command is valid and the email is unique")
    class WhenCommandIsValid {

        @BeforeEach
        void stubDependencies() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(FIRST_NAME, LAST_NAME, EMAIL))
                    .thenReturn(ExternalAuthId.of(KEYCLOAK_ID));
        }

        @Test
        @DisplayName("should return the newly created user's UUID")
        void should_return_newly_created_user_uuid_when_command_is_valid() {
            UUID result = sut.handle(validCommand());

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should save the aggregate exactly once — single-save flow")
        void should_save_aggregate_exactly_once_when_command_is_valid() {
            sut.handle(validCommand());

            verify(userRepository, times(1)).save(any(User.class));
        }

        @Test
        @DisplayName("should call the identity provider once with the correct arguments")
        void should_call_identity_provider_with_correct_arguments_when_command_is_valid() {
            sut.handle(validCommand());

            verify(identityProviderPort).createUser(FIRST_NAME, LAST_NAME, EMAIL);
        }

        @Test
        @DisplayName("should call the identity provider BEFORE saving — ExternalAuthId is part of the aggregate at build time")
        void should_call_identity_provider_before_saving_when_command_is_valid() {
            sut.handle(validCommand());

            InOrder order = inOrder(identityProviderPort, userRepository);
            order.verify(identityProviderPort).createUser(any(), any(), any());
            order.verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("should save the aggregate with ExternalAuthId already set")
        void should_save_aggregate_with_external_auth_id_set_when_command_is_valid() {
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

            sut.handle(validCommand());

            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getExternalAuthId()).isNotNull();
            assertThat(captor.getValue().getExternalAuthId().value()).isEqualTo(KEYCLOAK_ID);
        }

        @Test
        @DisplayName("should call sendAccountSetupEmail with the ExternalAuthId returned by the identity provider")
        void should_call_send_account_setup_email_with_returned_external_auth_id() {
            sut.handle(validCommand());

            verify(identityProviderPort).sendAccountSetupEmail(ExternalAuthId.of(KEYCLOAK_ID));
        }

        @Test
        @DisplayName("should still succeed when sendAccountSetupEmail throws — email failure is non-fatal")
        void should_still_succeed_when_send_account_setup_email_throws() {
            org.mockito.Mockito.doThrow(new RuntimeException("Mail server unavailable"))
                    .when(identityProviderPort).sendAccountSetupEmail(any());

            UUID result = sut.handle(validCommand());

            assertThat(result).isNotNull();
            verify(userRepository, times(1)).save(any(User.class));
        }

        @Test
        @DisplayName("should publish domain events after saving")
        void should_publish_domain_events_after_save_when_command_is_valid() {
            sut.handle(validCommand());

            verify(eventPublisher).publishAll(any());
        }

        @Test
        @DisplayName("should publish at least one domain event — UserCreatedEvent raised by the aggregate")
        void should_publish_at_least_one_domain_event_when_command_is_valid() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(validCommand());

            verify(eventPublisher).publishAll(captor.capture());
            assertThat(captor.getValue()).isNotEmpty();
        }
    }

    // =========================================================================
    // Email duplicate
    // =========================================================================

    @Nested
    @DisplayName("When the email is already taken")
    class WhenEmailAlreadyExists {

        @BeforeEach
        void stubEmailExists() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(true);
        }

        @Test
        @DisplayName("should throw DuplicateResourceException when the email is already taken")
        void should_throw_duplicate_resource_exception_when_email_already_exists() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(DuplicateResourceException.class);
        }

        @Test
        @DisplayName("should never call the identity provider when the email is already taken")
        void should_never_call_identity_provider_when_email_already_exists() {
            try { sut.handle(validCommand()); } catch (DuplicateResourceException ignored) {}

            verify(identityProviderPort, never()).createUser(any(), any(), any());
        }

        @Test
        @DisplayName("should never save the aggregate when the email is already taken")
        void should_never_save_aggregate_when_email_already_exists() {
            try { sut.handle(validCommand()); } catch (DuplicateResourceException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never publish domain events when the email is already taken")
        void should_never_publish_events_when_email_already_exists() {
            try { sut.handle(validCommand()); } catch (DuplicateResourceException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }

    // =========================================================================
    // Identity provider failure — createUser
    // =========================================================================

    @Nested
    @DisplayName("When the identity provider throws an exception on createUser")
    class WhenIdentityProviderFails {

        private final RuntimeException IDP_ERROR =
                new RuntimeException("Keycloak unavailable");

        @BeforeEach
        void stubIdpFailure() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenThrow(IDP_ERROR);
        }

        @Test
        @DisplayName("should propagate the identity provider exception without wrapping it")
        void should_propagate_identity_provider_exception_when_idp_fails() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isSameAs(IDP_ERROR);
        }

        @Test
        @DisplayName("should never save — IdP is called before save so no DB write occurs on failure")
        void should_never_save_when_idp_fails() {
            try { sut.handle(validCommand()); } catch (RuntimeException ignored) {}

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("should never publish domain events when the identity provider fails")
        void should_never_publish_events_when_idp_fails() {
            try { sut.handle(validCommand()); } catch (RuntimeException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }
}
