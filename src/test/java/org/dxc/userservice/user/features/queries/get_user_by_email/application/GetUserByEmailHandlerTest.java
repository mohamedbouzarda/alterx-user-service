package org.dxc.userservice.user.features.queries.get_user_by_email.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

@DisplayName("GetUserByEmailHandler")
class GetUserByEmailHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository       userRepository;
    private GetUserByEmailHandler sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final String      VALID_EMAIL_STR  = "fatima@dxc.com";
    private static final Email       EMAIL            = Email.of(VALID_EMAIL_STR);
    private static final UUID        USER_ID          = UUID.randomUUID();
    private static final ExternalAuthId EXTERNAL_AUTH_ID =
            ExternalAuthId.of(UUID.randomUUID().toString());

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    @BeforeEach
    void setUp() {
        userRepository = mock(IUserRepository.class);
        sut = new GetUserByEmailHandler(userRepository);
    }

    private User reconstituteActiveUser() {
        return User.reconstitute(
                USER_ID, EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now()
        );
    }

    // =========================================================================
    // User found
    // =========================================================================

    @Nested
    @DisplayName("When the user exists")
    class WhenUserExists {

        @BeforeEach
        void stubFindByEmail() {
            when(userRepository.findByEmail(EMAIL))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should return a non-null UserDetailResponse when the user exists")
        void should_return_non_null_response_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByEmailQuery(VALID_EMAIL_STR));

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should return a response with correctly mapped fields when the user exists")
        void should_return_response_with_correct_fields_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByEmailQuery(VALID_EMAIL_STR));

            assertThat(result.id()).isEqualTo(USER_ID);
            assertThat(result.email()).isEqualTo(VALID_EMAIL_STR);
            assertThat(result.firstName()).isEqualTo(FIRST_NAME.value());
            assertThat(result.lastName()).isEqualTo(LAST_NAME.value());
            assertThat(result.status()).isEqualTo(UserStatus.ACTIVE);
        }
    }

    // =========================================================================
    // User not found
    // =========================================================================

    @Nested
    @DisplayName("When the user does not exist")
    class WhenUserIsNotFound {

        @BeforeEach
        void stubFindByEmailEmpty() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when no user matches the email")
        void should_throw_resource_not_found_exception_when_user_does_not_exist() {
            assertThatThrownBy(() -> sut.handle(new GetUserByEmailQuery(VALID_EMAIL_STR)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // =========================================================================
    // Invalid email format — Email.of() validates before hitting the repo
    // =========================================================================

    @Nested
    @DisplayName("When the email format is invalid")
    class WhenEmailFormatIsInvalid {

        @Test
        @DisplayName("should throw InvalidValueObjectException when the email format is invalid")
        void should_throw_invalid_value_object_exception_when_email_format_is_invalid() {
            assertThatThrownBy(() -> sut.handle(new GetUserByEmailQuery("not-a-valid-email")))
                    .isInstanceOf(InvalidValueObjectException.class);
        }

        @Test
        @DisplayName("should never query the repository when the email format is invalid")
        void should_never_query_repository_when_email_format_is_invalid() {
            try { sut.handle(new GetUserByEmailQuery("not-a-valid-email")); }
            catch (InvalidValueObjectException ignored) {}

            verify(userRepository, never()).findByEmail(any());
        }
    }
}