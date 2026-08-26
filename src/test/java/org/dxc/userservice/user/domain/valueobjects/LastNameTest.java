package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("LastName Value Object")
class LastNameTest {

    @Nested
    @DisplayName("LastName.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create LastName with stripped value when input has surrounding whitespace")
        void should_create_last_name_with_stripped_value_when_input_has_surrounding_whitespace() {
            LastName sut = LastName.of("  Zahrae  ");

            assertThat(sut.value()).isEqualTo("Zahrae");
        }

        @Test
        @DisplayName("should preserve internal whitespace when compound last name has multiple words")
        void should_preserve_internal_whitespace_when_compound_last_name_has_multiple_words() {
            LastName sut = LastName.of("Ben Ali");

            assertThat(sut.value()).isEqualTo("Ben Ali");
        }

        @Test
        @DisplayName("should accept last name at exactly 100 characters")
        void should_accept_last_name_at_exactly_100_characters() {
            String raw = "Z".repeat(DomainConstraints.LAST_NAME_MAX_LENGTH);
            LastName sut = LastName.of(raw);

            assertThat(sut.value()).hasSize(DomainConstraints.LAST_NAME_MAX_LENGTH);
        }

        @Test
        @DisplayName("should consider two LastNames equal when they hold the same stripped value")
        void should_consider_two_last_names_equal_when_they_hold_the_same_stripped_value() {
            LastName sut = LastName.of("  El Fassi  ");
            LastName other = LastName.of("El Fassi");

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("LastName.of() — null and blank rejection")
    class WhenInputIsNullOrBlank {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> LastName.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is empty string")
        void should_throw_when_input_is_empty_string() {
            assertThatThrownBy(() -> LastName.of(""))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_BLANK_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is whitespace only")
        void should_throw_when_input_is_whitespace_only() {
            assertThatThrownBy(() -> LastName.of("   "))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_BLANK_MESSAGE);
        }
    }

    @Nested
    @DisplayName("LastName.of() — length rejection")
    class WhenInputExceedsMaxLength {

        @Test
        @DisplayName("should throw InvalidValueObjectException when name exceeds 100 characters")
        void should_throw_when_name_exceeds_100_characters() {
            String tooLong = "Z".repeat(DomainConstraints.LAST_NAME_MAX_LENGTH + 1);

            assertThatThrownBy(() -> LastName.of(tooLong))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.LAST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);
        }
    }
}