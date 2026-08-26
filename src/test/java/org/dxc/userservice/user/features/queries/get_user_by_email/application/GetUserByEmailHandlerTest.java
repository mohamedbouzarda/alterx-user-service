package org.dxc.userservice.user.features.queries.get_user_by_email.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.out.IGetUserByEmailReadModel;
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

    private IGetUserByEmailReadModel readModel;
    private GetUserByEmailHandler    sut;

    private static final String VALID_EMAIL_STR = "fatima@dxc.com";
    private static final UUID   USER_ID         = UUID.randomUUID();

    private static final UserDetailResponse RESPONSE = new UserDetailResponse(
            USER_ID,
            UUID.randomUUID().toString(),
            "Fatima",
            "Zahrae",
            VALID_EMAIL_STR,
            "+212600000000",
            LocalDate.of(1995, 6, 15),
            UserStatus.ACTIVE,
            Set.of(),
            Instant.EPOCH,
            null,
            null
    );

    @BeforeEach
    void setUp() {
        readModel = mock(IGetUserByEmailReadModel.class);
        sut = new GetUserByEmailHandler(readModel);
    }

    @Nested
    @DisplayName("When the user exists")
    class WhenUserExists {

        @BeforeEach
        void stubFindByEmail() {
            when(readModel.findByEmail(VALID_EMAIL_STR)).thenReturn(Optional.of(RESPONSE));
        }

        @Test
        @DisplayName("should return the UserDetailResponse from the read model")
        void should_return_response_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByEmailQuery(VALID_EMAIL_STR));

            assertThat(result).isSameAs(RESPONSE);
        }

        @Test
        @DisplayName("should return a response with the correct user ID and email")
        void should_return_response_with_correct_fields_when_user_exists() {
            UserDetailResponse result = sut.handle(new GetUserByEmailQuery(VALID_EMAIL_STR));

            assertThat(result.id()).isEqualTo(USER_ID);
            assertThat(result.email()).isEqualTo(VALID_EMAIL_STR);
        }
    }

    @Nested
    @DisplayName("When the user does not exist")
    class WhenUserIsNotFound {

        @BeforeEach
        void stubFindByEmailEmpty() {
            when(readModel.findByEmail(VALID_EMAIL_STR)).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when no user matches the email")
        void should_throw_resource_not_found_exception_when_user_does_not_exist() {
            assertThatThrownBy(() -> sut.handle(new GetUserByEmailQuery(VALID_EMAIL_STR)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("When the email format is invalid")
    class WhenEmailFormatIsInvalid {

        @Test
        @DisplayName("should throw InvalidValueObjectException before hitting the read model")
        void should_throw_invalid_value_object_exception_when_email_format_is_invalid() {
            assertThatThrownBy(() -> sut.handle(new GetUserByEmailQuery("not-a-valid-email")))
                    .isInstanceOf(InvalidValueObjectException.class);
        }

        @Test
        @DisplayName("should never query the read model when the email format is invalid")
        void should_never_query_read_model_when_email_format_is_invalid() {
            try { sut.handle(new GetUserByEmailQuery("not-a-valid-email")); }
            catch (InvalidValueObjectException ignored) {}

            verify(readModel, never()).findByEmail(any());
        }
    }
}
