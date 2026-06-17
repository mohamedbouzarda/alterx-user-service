package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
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

import java.time.LocalDate;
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
    private CreateUserHandler     sut;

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
        sut = new CreateUserHandler(userRepository, identityProviderPort, eventPublisher);
    }

    private CreateUserCommand validCommand() {
        return new CreateUserCommand(FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY);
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
}
