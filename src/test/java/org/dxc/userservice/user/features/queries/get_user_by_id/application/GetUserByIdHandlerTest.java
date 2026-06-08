package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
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
import static org.mockito.Mockito.when;

@DisplayName("GetUserByIdHandler")
class GetUserByIdHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IUserRepository    userRepository;
    private GetUserByIdHandler sut;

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
    private static final Instant     CREATED_AT = Instant.now();

    @BeforeEach
    void setUp() {
        userRepository = mock(IUserRepository.class);
        sut = new GetUserByIdHandler(userRepository);
    }

    private User reconstituteActiveUser() {
        return User.reconstitute(
                USER_ID, EXTERNAL_AUTH_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), CREATED_AT
        );
    }

    // =========================================================================
    // User found
    // =========================================================================

    @Nested
    @DisplayName("When the user exists")
    class WhenUserExists {

        @BeforeEach
        void stubFindById() {
            when(userRepository.findById(USER_ID))
                    .thenReturn(Optional.of(reconstituteActiveUser()));
        }

        @Test
        @DisplayName("should return a non-null UserDetailResponse when the user exists")
        void should_return_non_null_response_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByIdQuery(USER_ID));

            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("should return a response with the correct user ID")
        void should_return_response_with_correct_id_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByIdQuery(USER_ID));

            assertThat(result.id()).isEqualTo(USER_ID);
        }

        @Test
        @DisplayName("should return a response with correctly mapped scalar fields")
        void should_return_response_with_correctly_mapped_fields_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByIdQuery(USER_ID));

            assertThat(result.firstName()).isEqualTo(FIRST_NAME.value());
            assertThat(result.lastName()).isEqualTo(LAST_NAME.value());
            assertThat(result.email()).isEqualTo(EMAIL.value());
            assertThat(result.phone()).isEqualTo(PHONE.value());
            assertThat(result.birthday()).isEqualTo(BIRTHDAY.value());
            assertThat(result.status()).isEqualTo(UserStatus.ACTIVE);
            assertThat(result.externalAuthId()).isEqualTo(EXTERNAL_AUTH_ID.value());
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
            assertThatThrownBy(() -> sut.handle(new GetUserByIdQuery(USER_ID)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}