package org.dxc.userservice.user.features.commands.reset_password.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.events.PasswordResetRequestedEvent;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("ResetPasswordHandler")
class ResetPasswordHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository    userRepository;
    private IEventPublisher    eventPublisher;
    private ResetPasswordHandler sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID           USER_ID          = UUID.randomUUID();
    private static final UUID           REQUESTER_ID     = UUID.randomUUID();
    private static final ExternalAuthId EXTERNAL_AUTH_ID =
            ExternalAuthId.of(UUID.randomUUID().toString());

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    @BeforeEach
    void setUp() {
        userRepository = mock(IUserRepository.class);
        eventPublisher = mock(IEventPublisher.class);
        sut = new ResetPasswordHandler(userRepository, eventPublisher);
    }

    private ResetPasswordCommand validCommand() {
        return new ResetPasswordCommand(USER_ID, REQUESTER_ID);
    }

    private User reconstituteUser(UserStatus status) {
        return User.reconstitute(
                USER_ID,
                EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                status,
                Set.of(),
                Instant.now()
        );
    }

    // =========================================================================
    // Happy path — user ACTIVE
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
        @DisplayName("should publish a PasswordResetRequestedEvent")
        void should_publish_password_reset_requested_event_when_user_is_active() {
            sut.handle(validCommand());

            verify(eventPublisher).publishAll(any());
        }

        @Test
        @DisplayName("should publish exactly one event carrying the user's ExternalAuthId")
        void should_publish_event_carrying_correct_external_auth_id_when_user_is_active() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<IDomainEvent>> captor = ArgumentCaptor.forClass(List.class);

            sut.handle(validCommand());

            verify(eventPublisher).publishAll(captor.capture());
            assertThat(captor.getValue()).hasSize(1);
            assertThat(captor.getValue().get(0)).isInstanceOf(PasswordResetRequestedEvent.class);
            PasswordResetRequestedEvent event = (PasswordResetRequestedEvent) captor.getValue().get(0);
            assertThat(event.getExternalAuthId()).isEqualTo(EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should never save — reset is purely event-driven, no DB write needed")
        void should_never_save_to_database_when_user_is_active() {
            sut.handle(validCommand());

            verify(userRepository, never()).save(any());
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
        @DisplayName("should never publish events when the user does not exist")
        void should_never_publish_events_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }

        @Test
        @DisplayName("should never save when the user does not exist")
        void should_never_save_when_user_does_not_exist() {
            try { sut.handle(validCommand()); } catch (ResourceNotFoundException ignored) {}

            verify(userRepository, never()).save(any());
        }
    }

    // =========================================================================
    // User INACTIVE — handler rejects the reset
    // =========================================================================

    @Nested
    @DisplayName("When the user is INACTIVE")
    class WhenUserIsInactive {

        @BeforeEach
        void stubFindByIdWithInactiveUser() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteUser(UserStatus.INACTIVE)));
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when the user is INACTIVE")
        void should_throw_invalid_state_transition_exception_when_user_is_inactive() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(InvalidEntityStateTransitionException.class);
        }

        @Test
        @DisplayName("should never publish events when the user is INACTIVE")
        void should_never_publish_events_when_user_is_inactive() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(eventPublisher, never()).publishAll(any());
        }

        @Test
        @DisplayName("should never save when the user is INACTIVE")
        void should_never_save_when_user_is_inactive() {
            try { sut.handle(validCommand()); } catch (InvalidEntityStateTransitionException ignored) {}

            verify(userRepository, never()).save(any());
        }
    }
}
