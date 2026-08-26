package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("PhoneNumber Value Object")
class PhoneNumberTest {

    @Nested
    @DisplayName("PhoneNumber.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create PhoneNumber and strip internal spaces when input uses spaced E.164 format")
        void should_create_phone_number_and_strip_internal_spaces_when_input_uses_spaced_e164_format() {
            PhoneNumber sut = PhoneNumber.of("+212 600 123 456");

            assertThat(sut.value()).isEqualTo("+212600123456");
        }

        @Test
        @DisplayName("should accept compact E.164 phone number without modification")
        void should_accept_compact_e164_phone_number_without_modification() {
            PhoneNumber sut = PhoneNumber.of("+212600000000");

            assertThat(sut.value()).isEqualTo("+212600000000");
        }

        @Test
        @DisplayName("should accept E.164 number at the minimum length boundary of 8 characters")
        void should_accept_e164_number_at_the_minimum_length_boundary() {
            // + then 7 digits = 8 chars — minimum valid E.164
            PhoneNumber sut = PhoneNumber.of("+1234567");

            assertThat(sut.value()).isEqualTo("+1234567");
        }

        @Test
        @DisplayName("should consider two PhoneNumbers equal when they normalize to the same value")
        void should_consider_two_phone_numbers_equal_when_they_normalize_to_the_same_value() {
            PhoneNumber sut = PhoneNumber.of("+212 600 000 000");
            PhoneNumber other = PhoneNumber.of("+212600000000");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("PhoneNumber.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> PhoneNumber.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> PhoneNumber.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> PhoneNumber.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("PhoneNumber.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number after space-stripping exceeds 20 characters")
        void should_throw_when_phone_number_after_stripping_exceeds_20_characters() {
            // 21 chars after removing spaces: +1 + 19 digits
            String tooLong = "+1234567890123456789 0"; // after strip/space-removal = 22 chars

            assertThatThrownBy(() -> PhoneNumber.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }

    @Nested
    @DisplayName("PhoneNumber.of() — format rejection")
    class WhenInputHasInvalidFormat {

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number does not start with plus sign")
        void should_throw_when_phone_does_not_start_with_plus_sign() {
            assertThatThrownBy(() -> PhoneNumber.of("0600123456"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number starts with plus-zero")
        void should_throw_when_phone_starts_with_plus_zero() {
            assertThatThrownBy(() -> PhoneNumber.of("+0123456789"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number has fewer than 7 digits after the plus sign")
        void should_throw_when_phone_has_fewer_than_7_digits_after_plus() {
            // +1 + 5 digits = 7 chars total — too short (min is 8 chars)
            assertThatThrownBy(() -> PhoneNumber.of("+123456"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when phone number contains letters")
        void should_throw_when_phone_contains_letters() {
            assertThatThrownBy(() -> PhoneNumber.of("+33ABCDEFGH"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);
        }
    }
}