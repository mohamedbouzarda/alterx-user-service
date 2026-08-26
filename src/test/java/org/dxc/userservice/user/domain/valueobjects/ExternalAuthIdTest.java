package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExternalAuthId Value Object")
class ExternalAuthIdTest {

    private static final String VALID_UUID = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";

    @Nested
    @DisplayName("ExternalAuthId.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create ExternalAuthId when input is a valid UUID string")
        void should_create_external_auth_id_when_input_is_a_valid_uuid_string() {
            ExternalAuthId sut = ExternalAuthId.of(VALID_UUID);

            assertThat(sut.value()).isEqualTo(VALID_UUID);
        }

        @Test
        @DisplayName("should strip surrounding whitespace before validating the UUID")
        void should_strip_surrounding_whitespace_before_validating_the_uuid() {
            ExternalAuthId sut = ExternalAuthId.of("  " + VALID_UUID + "  ");

            assertThat(sut.value()).isEqualTo(VALID_UUID);
        }

        @Test
        @DisplayName("should accept any random UUID produced by UUID.randomUUID()")
        void should_accept_any_random_uuid_produced_by_uuid_random_uuid() {
            String freshUuid = UUID.randomUUID().toString();
            ExternalAuthId sut = ExternalAuthId.of(freshUuid);

            assertThat(sut.value()).isEqualTo(freshUuid);
        }

        @Test
        @DisplayName("should consider two ExternalAuthIds equal when they hold the same UUID string")
        void should_consider_two_external_auth_ids_equal_when_they_hold_the_same_uuid_string() {
            ExternalAuthId sut = ExternalAuthId.of(VALID_UUID);
            ExternalAuthId other = ExternalAuthId.of(VALID_UUID);

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("ExternalAuthId.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> ExternalAuthId.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must not be blank.");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> ExternalAuthId.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must not be blank.");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> ExternalAuthId.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must not be blank.");
        }
    }

    @Nested
    @DisplayName("ExternalAuthId.of() — invalid UUID format rejection")
    class WhenInputIsNotAValidUuid {

        @Test
        @DisplayName("should throw InvalidValueObjectException and include the rejected value when input is not a UUID")
        void should_throw_and_include_rejected_value_when_input_is_not_a_uuid() {
            String notAUuid = "not-a-uuid";

            assertThatThrownBy(() -> ExternalAuthId.of(notAUuid))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must be a valid UUID, got: [" + notAUuid + "].");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is a UUID with one segment missing")
        void should_throw_when_input_is_a_uuid_with_one_segment_missing() {
            String malformed = "a1b2c3d4-e5f6-7890-abcd"; // missing last segment

            assertThatThrownBy(() -> ExternalAuthId.of(malformed))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage("External auth ID must be a valid UUID, got: [" + malformed + "].");
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is a plain integer string")
        void should_throw_when_input_is_a_plain_integer_string() {
            assertThatThrownBy(() -> ExternalAuthId.of("12345"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessageContaining("External auth ID must be a valid UUID");
        }
    }
}