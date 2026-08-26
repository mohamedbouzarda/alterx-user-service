package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Email Value Object")
class EmailTest {

    @Nested
    @DisplayName("Email.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create Email and normalize to lowercase when input is valid mixed-case")
        void should_create_email_and_normalize_to_lowercase_when_input_is_valid_mixed_case() {
            Email sut = Email.of("Fatima.Zahrae@Example.COM");

            assertThat(sut.value()).isEqualTo("fatima.zahrae@example.com");
        }

        @Test
        @DisplayName("should strip leading and trailing whitespace when input has surrounding spaces")
        void should_strip_leading_and_trailing_whitespace_when_input_has_surrounding_spaces() {
            Email sut = Email.of("  user@example.com  ");

            assertThat(sut.value()).isEqualTo("user@example.com");
        }

        @Test
        @DisplayName("should consider two Emails equal when they have the same normalized value")
        void should_consider_two_emails_equal_when_they_have_the_same_normalized_value() {
            Email sut = Email.of("ALICE@EXAMPLE.COM");
            Email other = Email.of("alice@example.com");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }

        @Test
        @DisplayName("should accept email at exactly the max length boundary")
        void should_accept_email_at_exactly_the_max_length_boundary() {
            // local part padded to reach exactly 255 chars
            String local = "a".repeat(243);
            String raw = local + "@example.com"; // 243 + 12 = 255
            Email sut = Email.of(raw);

            assertThat(sut.value()).hasSize(DomainConstraints.EMAIL_MAX_LENGTH);
        }

        @Test
        @DisplayName("should accept email with plus-sign addressing")
        void should_accept_email_with_plus_sign_addressing() {
            Email sut = Email.of("user+tag@example.org");

            assertThat(sut.value()).isEqualTo("user+tag@example.org");
        }
    }

    @Nested
    @DisplayName("Email.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> Email.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> Email.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> Email.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Email.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when email exceeds 255 characters")
        void should_throw_when_email_exceeds_255_characters() {
            String local = "a".repeat(244);
            String tooLong = local + "@example.com"; // 244 + 12 = 256 chars

            assertThatThrownBy(() -> Email.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Email.of() — format rejection")
    class WhenInputHasInvalidFormat {

        @Test
        @DisplayName("should throw InvalidValueObjectException when email has no at-sign")
        void should_throw_when_email_has_no_at_sign() {
            assertThatThrownBy(() -> Email.of("notanemail.com"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when email has no domain")
        void should_throw_when_email_has_no_domain() {
            assertThatThrownBy(() -> Email.of("user@"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when email has no TLD")
        void should_throw_when_email_has_no_tld() {
            assertThatThrownBy(() -> Email.of("user@domain"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when local part is missing before at-sign")
        void should_throw_when_local_part_is_missing_before_at_sign() {
            assertThatThrownBy(() -> Email.of("@example.com"))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);
        }
    }
}