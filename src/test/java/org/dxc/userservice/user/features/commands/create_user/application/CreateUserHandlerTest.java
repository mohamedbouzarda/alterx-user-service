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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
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
    private static final String      TEMP_PASS     = "Temp@1234!";
    private static final String      KEYCLOAK_ID   = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        sut = new CreateUserHandler(userRepository, identityProviderPort, eventPublisher);
    }

    /**
     * Construit une commande valide avec tous les 7 champs dans l'ordre exact
     * du record : (requesterId, firstName, lastName, email, phone, birthday, temporaryPassword).
     */
    private CreateUserCommand validCommand() {
        return new CreateUserCommand(
                REQUESTER_ID,
                FIRST_NAME,
                LAST_NAME,
                EMAIL,
                PHONE,
                BIRTHDAY,
                TEMP_PASS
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
            when(identityProviderPort.createUser(FIRST_NAME, LAST_NAME, EMAIL, TEMP_PASS))
                    .thenReturn(ExternalAuthId.of(KEYCLOAK_ID));
        }

        @Test
        @DisplayName("should return the newly created user's UUID")
        void should_return_newly_created_user_uuid_when_command_is_valid() {
            UUID result = sut.handle(validCommand());

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should save the aggregate exactly twice — once before and once after the IdP call")
        void should_save_aggregate_twice_when_command_is_valid() {
            sut.handle(validCommand());

            verify(userRepository, times(2)).save(any(User.class));
        }

        @Test
        @DisplayName("should call the identity provider once with the correct arguments")
        void should_call_identity_provider_with_correct_arguments_when_command_is_valid() {
            sut.handle(validCommand());

            verify(identityProviderPort).createUser(FIRST_NAME, LAST_NAME, EMAIL, TEMP_PASS);
        }

        @Test
        @DisplayName("should publish domain events after the second save")
        void should_publish_domain_events_after_second_save_when_command_is_valid() {
            sut.handle(validCommand());

            verify(eventPublisher).publishAll(any());
        }

        @Test
        @DisplayName("should persist the aggregate before calling the identity provider — rollback safety guarantee")
        void should_persist_before_calling_identity_provider_when_command_is_valid() {
            sut.handle(validCommand());

            InOrder order = inOrder(userRepository, identityProviderPort);
            order.verify(userRepository).save(any(User.class));
            order.verify(identityProviderPort).createUser(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should link the ExternalAuthId on the aggregate before the second save")
        void should_link_external_auth_id_before_second_save_when_command_is_valid() {
            // ArgumentCaptor captures references, not snapshots — the handler reuses the same
            // User instance for both saves. We use doAnswer to snapshot externalAuthId
            // at the exact moment each save() is invoked, before the object is mutated further.
            List<ExternalAuthId> idsAtSaveTime = new ArrayList<>();

            doAnswer(invocation -> {
                User u = invocation.getArgument(0);
                idsAtSaveTime.add(u.getExternalAuthId()); // snapshot state NOW
                return null;
            }).when(userRepository).save(any(User.class));

            sut.handle(validCommand());

            assertThat(idsAtSaveTime).hasSize(2);
            // First save : ExternalAuthId not yet linked
            assertThat(idsAtSaveTime.get(0)).isNull();
            // Second save : ExternalAuthId linked with the value returned by the IdP
            assertThat(idsAtSaveTime.get(1)).isNotNull();
            assertThat(idsAtSaveTime.get(1).value()).isEqualTo(KEYCLOAK_ID);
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

            verify(identityProviderPort, never()).createUser(any(), any(), any(), any());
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
    // Identity provider failure
    // =========================================================================

    @Nested
    @DisplayName("When the identity provider throws an exception")
    class WhenIdentityProviderFails {

        private final RuntimeException IDP_ERROR =
                new RuntimeException("Keycloak unavailable");

        @BeforeEach
        void stubIdpFailure() {
            when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
            when(identityProviderPort.createUser(any(), any(), any(), any()))
                    .thenThrow(IDP_ERROR);
        }

        @Test
        @DisplayName("should propagate the identity provider exception without wrapping it")
        void should_propagate_identity_provider_exception_when_idp_fails() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isSameAs(IDP_ERROR);
        }

        @Test
        @DisplayName("should perform exactly one save before the IdP failure — no second save")
        void should_perform_only_first_save_when_idp_fails() {
            try { sut.handle(validCommand()); } catch (RuntimeException ignored) {}

            verify(userRepository, times(1)).save(any());
        }

        @Test
        @DisplayName("should never publish domain events when the identity provider fails")
        void should_never_publish_events_when_idp_fails() {
            try { sut.handle(validCommand()); } catch (RuntimeException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }
}