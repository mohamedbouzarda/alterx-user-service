package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("FirstName Value Object")
class FirstNameTest {

    @Nested
    @DisplayName("FirstName.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create FirstName with stripped value when input has surrounding whitespace")
        void should_create_first_name_with_stripped_value_when_input_has_surrounding_whitespace() {
            FirstName sut = FirstName.of("  Fatima  ");

            assertThat(sut.value()).isEqualTo("Fatima");
        }

        @Test
        @DisplayName("should preserve internal whitespace when name has multiple words")
        void should_preserve_internal_whitespace_when_name_has_multiple_words() {
            FirstName sut = FirstName.of("Mary Ann");

            assertThat(sut.value()).isEqualTo("Mary Ann");
        }

        @Test
        @DisplayName("should accept first name at exactly 100 characters")
        void should_accept_first_name_at_exactly_100_characters() {
            String raw = "A".repeat(DomainConstraints.FIRST_NAME_MAX_LENGTH);
            FirstName sut = FirstName.of(raw);

            assertThat(sut.value()).hasSize(DomainConstraints.FIRST_NAME_MAX_LENGTH);
        }

        @Test
        @DisplayName("should consider two FirstNames equal when they hold the same value")
        void should_consider_two_first_names_equal_when_they_hold_the_same_value() {
            FirstName sut = FirstName.of("  Karim  ");
            FirstName other = FirstName.of("Karim");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("FirstName.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> FirstName.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> FirstName.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> FirstName.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("FirstName.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when name exceeds 100 characters")
        void should_throw_when_name_exceeds_100_characters() {
            String tooLong = "A".repeat(DomainConstraints.FIRST_NAME_MAX_LENGTH + 1);

            assertThatThrownBy(() -> FirstName.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.FIRST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }
}