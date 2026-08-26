package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Birthday Value Object")
class BirthdayTest {

    @Nested
    @DisplayName("Birthday.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create Birthday when date is in the past and user is older than 18 years")
        void should_create_birthday_when_date_is_in_the_past_and_user_is_older_than_18() {
            LocalDate date = LocalDate.now().minusYears(25);
            Birthday sut = Birthday.of(date);

            assertThat(sut.value()).isEqualTo(date);
        }

        @Test
        @DisplayName("should create Birthday when user turns exactly 18 years old today")
        void should_create_birthday_when_user_turns_exactly_18_years_old_today() {
            LocalDate eighteenthBirthday = LocalDate.now().minusYears(DomainConstraints.MINIMUM_AGE_YEARS);
            Birthday sut = Birthday.of(eighteenthBirthday);

            assertThat(sut.age()).isEqualTo(DomainConstraints.MINIMUM_AGE_YEARS);
        }

        @Test
        @DisplayName("should return correct age in years for a known birthday")
        void should_return_correct_age_in_years_for_a_known_birthday() {
            LocalDate date = LocalDate.now().minusYears(30);
            Birthday sut = Birthday.of(date);

            assertThat(sut.age()).isEqualTo(30);
        }

        @Test
        @DisplayName("should consider two Birthdays equal when they hold the same date")
        void should_consider_two_birthdays_equal_when_they_hold_the_same_date() {
            LocalDate date = LocalDate.of(1990, 6, 15);
            Birthday sut = Birthday.of(date);
            Birthday other = Birthday.of(date);

            assertThat(sut).isEqualTo(other);
            assertThat(sut.hashCode()).isEqualTo(other.hashCode());
        }
    }

    @Nested
    @DisplayName("Birthday.of() — null rejection")
    class WhenInputIsNull {

        @Test
        @DisplayName("should throw InvalidValueObjectException when input is null")
        void should_throw_when_input_is_null() {
            assertThatThrownBy(() -> Birthday.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_NULL_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Birthday.of() — future date rejection")
    class WhenInputIsNotInThePast {

        @Test
        @DisplayName("should throw InvalidValueObjectException when date is today")
        void should_throw_when_date_is_today() {
            assertThatThrownBy(() -> Birthday.of(LocalDate.now()))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_FUTURE_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when date is in the future")
        void should_throw_when_date_is_in_the_future() {
            LocalDate tomorrow = LocalDate.now().plusDays(1);

            assertThatThrownBy(() -> Birthday.of(tomorrow))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_FUTURE_MESSAGE);
        }
    }

    @Nested
    @DisplayName("Birthday.of() — minimum age rejection")
    class WhenUserIsTooYoung {

        @Test
        @DisplayName("should throw InvalidValueObjectException when user is one day short of 18 years old")
        void should_throw_when_user_is_one_day_short_of_18_years_old() {
            // born one day after the 18-years-ago cutoff → age = 17 years 364 days
            LocalDate oneDayShortOf18 = LocalDate.now()
                    .minusYears(DomainConstraints.MINIMUM_AGE_YEARS)
                    .plusDays(1);

            assertThatThrownBy(() -> Birthday.of(oneDayShortOf18))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_MINIMUM_AGE_MESSAGE);
        }

        @Test
        @DisplayName("should throw InvalidValueObjectException when user is clearly under 18")
        void should_throw_when_user_is_clearly_under_18() {
            LocalDate fiveYearsAgo = LocalDate.now().minusYears(5);

            assertThatThrownBy(() -> Birthday.of(fiveYearsAgo))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessage(DomainConstraints.BIRTHDAY_MINIMUM_AGE_MESSAGE);
        }
    }
}