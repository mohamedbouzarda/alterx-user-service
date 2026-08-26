package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TeamId Value Object")
class TeamIdTest {

    private static final UUID VALID_UUID = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");

    @Nested
    @DisplayName("TeamId.of() — happy path")
    class WhenInputIsValid {

        @Test
        @DisplayName("should create TeamId and expose the same UUID via value()")
        void should_create_team_id_and_expose_uuid() {
            TeamId sut = TeamId.of(VALID_UUID);

            assertThat(sut.value()).isEqualTo(VALID_UUID);
        }

        @Test
        @DisplayName("should consider two TeamIds equal when they wrap the same UUID")
        void should_be_equal_when_same_uuid() {
            TeamId a = TeamId.of(VALID_UUID);
            TeamId b = TeamId.of(VALID_UUID);

            assertThat(a).isEqualTo(b);
            assertThat(a.hashCode()).isEqualTo(b.hashCode());
        }

        @Test
        @DisplayName("should not be equal when wrapping different UUIDs")
        void should_not_be_equal_when_different_uuid() {
            TeamId a = TeamId.of(VALID_UUID);
            TeamId b = TeamId.of(UUID.randomUUID());

            assertThat(a).isNotEqualTo(b);
        }

        @Test
        @DisplayName("toString() should return the UUID string representation")
        void should_return_uuid_string_from_toString() {
            TeamId sut = TeamId.of(VALID_UUID);

            assertThat(sut.toString()).isEqualTo(VALID_UUID.toString());
        }
    }

    @Nested
    @DisplayName("TeamId.of() — null rejection")
    class WhenInputIsNull {

        @Test
        @DisplayName("should throw InvalidValueObjectException when UUID is null")
        void should_throw_when_uuid_is_null() {
            assertThatThrownBy(() -> TeamId.of(null))
                    .isInstanceOf(InvalidValueObjectException.class)
                    .hasMessageContaining("TeamId");
        }
    }
}
