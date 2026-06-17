package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.user.application.UserCreationService;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("CreateUserHandler")
class CreateUserHandlerTest {

    private UserCreationService creationService;
    private CreateUserHandler   sut;

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    @BeforeEach
    void setUp() {
        creationService = mock(UserCreationService.class);
        sut = new CreateUserHandler(creationService);
    }

    private CreateUserCommand validCommand() {
        return new CreateUserCommand(FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY);
    }

    @Nested
    @DisplayName("When the command is valid")
    class WhenCommandIsValid {

        private static final UUID CREATED_ID = UUID.randomUUID();

        @BeforeEach
        void stub() {
            when(creationService.createUser(any(), any(), any(), any(), any()))
                    .thenReturn(CREATED_ID);
        }

        @Test
        @DisplayName("should return the UUID from UserCreationService")
        void should_return_uuid_from_service() {
            assertThat(sut.handle(validCommand())).isEqualTo(CREATED_ID);
        }

        @Test
        @DisplayName("should delegate to UserCreationService with all command fields")
        void should_delegate_to_creation_service() {
            sut.handle(validCommand());
            verify(creationService).createUser(FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY);
        }
    }

    @Nested
    @DisplayName("When UserCreationService throws DuplicateResourceException")
    class WhenEmailAlreadyExists {

        @BeforeEach
        void stub() {
            when(creationService.createUser(any(), any(), any(), any(), any()))
                    .thenThrow(new DuplicateResourceException("User", EMAIL.value()));
        }

        @Test
        @DisplayName("should propagate DuplicateResourceException")
        void should_propagate_duplicate_exception() {
            assertThatThrownBy(() -> sut.handle(validCommand()))
                    .isInstanceOf(DuplicateResourceException.class);
        }
    }

    @Nested
    @DisplayName("When UserCreationService throws a runtime exception")
    class WhenServiceFails {

        private final RuntimeException SERVICE_ERROR = new RuntimeException("IdP unavailable");

        @BeforeEach
        void stub() {
            when(creationService.createUser(any(), any(), any(), any(), any()))
                    .thenThrow(SERVICE_ERROR);
        }

        @Test
        @DisplayName("should propagate the exception without wrapping")
        void should_propagate_exception() {
            assertThatThrownBy(() -> sut.handle(validCommand())).isSameAs(SERVICE_ERROR);
        }
    }
}
