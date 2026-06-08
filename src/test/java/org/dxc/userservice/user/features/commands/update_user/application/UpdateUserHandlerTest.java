package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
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

@DisplayName("UpdateUserHandler")
class UpdateUserHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository     userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher     eventPublisher;
    private UpdateUserHandler   sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID           USER_ID          = UUID.randomUUID();
    private static final UUID           REQUESTER_ID     = UUID.randomUUID();
    private static final ExternalAuthId EXTERNAL_AUTH_ID =
            ExternalAuthId.of(UUID.randomUUID().toString());

    // Valeurs originales stockées dans l'agrégat
    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    // Nouvelles valeurs passées dans les commandes
    private static final FirstName   NEW_FIRST_NAME = FirstName.of("Nadia");
    private static final LastName    NEW_LAST_NAME  = LastName.of("Benali");
    private static final PhoneNumber NEW_PHONE      = PhoneNumber.of("+212700000001");
    private static final Birthday    NEW_BIRTHDAY   = Birthday.of(LocalDate.of(1998, 3, 20));

    @BeforeEach
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        sut = new UpdateUserHandler(userRepository, identityProviderPort, eventPublisher);
    }

    private User reconstituteActiveUser() {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE,
                Set.of(),
                Instant.now()
        );
    }

    // =========================================================================
    // Tous les champs fournis — IdP doit être synchronisé
    // =========================================================================

    @Nested
    @DisplayName("When all fields are provided — name change triggers IdP sync")
    class WhenAllFieldsAreProvided {

        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID, REQUESTER_ID,
                NEW_FIRST_NAME, NEW_LAST_NAME, NEW_PHONE, NEW_BIRTHDAY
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

            verify(identityProviderPort).updateProfile(any(), any(), any());
        }

        @Test
        @DisplayName("should call updateProfile on IdP with the ExternalAuthId and updated name values")
        void should_call_update_profile_with_correct_arguments_when_all_fields_are_provided() {
            sut.handle(command);

            // After updateProfile(), user.getFirstName() returns NEW_FIRST_NAME
            verify(identityProviderPort).updateProfile(EXTERNAL_AUTH_ID, NEW_FIRST_NAME, NEW_LAST_NAME);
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
            order.verify(identityProviderPort).updateProfile(any(), any(), any());
        }
    }

    // =========================================================================
    // Seulement phone et birthday — pas de changement de nom → pas d'appel IdP
    // =========================================================================

    @Nested
    @DisplayName("When only phone and birthday are provided — no name change, no IdP sync")
    class WhenOnlyNonNameFieldsAreProvided {

        // firstName = null, lastName = null → condition (firstName != null || lastName != null) is FALSE
        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID, REQUESTER_ID,
                null, null, NEW_PHONE, NEW_BIRTHDAY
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

            verify(identityProviderPort, never()).updateProfile(any(), any(), any());
        }

        @Test
        @DisplayName("should still publish domain events even when the IdP is not called")
        void should_still_publish_domain_events_when_only_non_name_fields_are_provided() {
            sut.handle(command);

            verify(eventPublisher).publishAll(any());
        }
    }

    // =========================================================================
    // Seulement firstName — couvre le || dans la condition IdP
    // =========================================================================

    @Nested
    @DisplayName("When only firstName is provided — partial name change still triggers IdP sync")
    class WhenOnlyFirstNameIsProvided {

        // lastName = null but firstName != null → condition is TRUE
        private final UpdateUserCommand command = new UpdateUserCommand(
                USER_ID, REQUESTER_ID,
                NEW_FIRST_NAME, null, null, null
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

            // After updateProfile(NEW_FIRST_NAME, null, null, null),
            // user.getFirstName() = NEW_FIRST_NAME, user.getLastName() = original LAST_NAME
            verify(identityProviderPort).updateProfile(EXTERNAL_AUTH_ID, NEW_FIRST_NAME, LAST_NAME);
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
                USER_ID, REQUESTER_ID,
                NEW_FIRST_NAME, NEW_LAST_NAME, NEW_PHONE, NEW_BIRTHDAY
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

            verify(identityProviderPort, never()).updateProfile(any(), any(), any());
        }

        @Test
        @DisplayName("should never publish events when the user does not exist")
        void should_never_publish_events_when_user_does_not_exist() {
            try { sut.handle(command); } catch (ResourceNotFoundException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }
    }
}