package org.dxc.userservice.user.features.commands.import_users.adapter.in.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JsonUserFileParser")
class JsonUserFileParserTest {

    private JsonUserFileParser sut;

    @BeforeEach
    void setUp() {
        // Use the default ObjectMapper — same configuration as Spring Boot's auto-configured one
        sut = new JsonUserFileParser(new ObjectMapper());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private byte[] bytes(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }

    // =========================================================================
    // supports()
    // =========================================================================

    @Nested
    @DisplayName("supports()")
    class Supports {

        @Test
        @DisplayName("returns true for .json filename")
        void should_support_json_extension() {
            assertThat(sut.supports("users.json")).isTrue();
        }

        @Test
        @DisplayName("returns true regardless of case")
        void should_support_json_extension_case_insensitive() {
            assertThat(sut.supports("USERS.JSON")).isTrue();
        }

        @Test
        @DisplayName("returns false for .csv filename")
        void should_not_support_csv_extension() {
            assertThat(sut.supports("users.csv")).isFalse();
        }

        @Test
        @DisplayName("returns false for unknown extension")
        void should_not_support_unknown_extension() {
            assertThat(sut.supports("users.xlsx")).isFalse();
        }
    }

    // =========================================================================
    // parse() — happy path
    // =========================================================================

    @Nested
    @DisplayName("parse() — valid JSON")
    class ParseValid {

        @Test
        @DisplayName("should return one row per JSON object")
        void should_return_one_row_per_object() {
            String json = """
                    [
                      {"firstName":"Alice","lastName":"Durand","email":"alice@example.com","phone":"+33612345678","birthday":"1990-05-15"},
                      {"firstName":"Bob","lastName":"Martin","email":"bob@example.com","phone":"+33698765432","birthday":"1985-03-20"}
                    ]
                    """;

            List<UserImportRow> rows = sut.parse(bytes(json));

            assertThat(rows).hasSize(2);
        }

        @Test
        @DisplayName("should map all fields correctly")
        void should_map_all_fields_correctly() {
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":"alice@example.com","phone":"+33612345678","birthday":"1990-05-15"}]
                    """;

            UserImportRow row = sut.parse(bytes(json)).get(0);

            assertThat(row.firstName()).isEqualTo("Alice");
            assertThat(row.lastName()).isEqualTo("Durand");
            assertThat(row.email()).isEqualTo("alice@example.com");
            assertThat(row.phone()).isEqualTo("+33612345678");
            assertThat(row.birthday()).isEqualTo("1990-05-15");
        }

        @Test
        @DisplayName("should assign 1-based rowIndex")
        void should_assign_one_based_row_index() {
            String json = """
                    [
                      {"firstName":"Alice","lastName":"Durand","email":"alice@example.com","phone":"+33612345678","birthday":"1990-05-15"},
                      {"firstName":"Bob","lastName":"Martin","email":"bob@example.com","phone":"+33698765432","birthday":"1985-03-20"}
                    ]
                    """;

            List<UserImportRow> rows = sut.parse(bytes(json));

            assertThat(rows.get(0).rowIndex()).isEqualTo(1);
            assertThat(rows.get(1).rowIndex()).isEqualTo(2);
        }

        @Test
        @DisplayName("should ignore extra fields in the JSON object")
        void should_ignore_extra_fields() {
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":"alice@example.com",
                      "phone":"+33612345678","birthday":"1990-05-15","role":"ADMIN","extra":"ignored"}]
                    """;

            List<UserImportRow> rows = sut.parse(bytes(json));

            assertThat(rows).hasSize(1);
            assertThat(rows.get(0).firstName()).isEqualTo("Alice");
        }

        @Test
        @DisplayName("should parse teamId when provided as a valid UUID string")
        void should_parse_team_id_when_provided() {
            String teamId = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee";
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":"alice@example.com",
                      "phone":"+33612345678","birthday":"1990-05-15","teamId":"%s"}]
                    """.formatted(teamId);

            UserImportRow row = sut.parse(bytes(json)).get(0);

            assertThat(row.teamId()).isEqualTo(teamId);
        }

        @Test
        @DisplayName("should set teamId to null when the field is absent from the JSON object")
        void should_set_team_id_to_null_when_absent() {
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":"alice@example.com",
                      "phone":"+33612345678","birthday":"1990-05-15"}]
                    """;

            UserImportRow row = sut.parse(bytes(json)).get(0);

            assertThat(row.teamId()).isNull();
        }

        @Test
        @DisplayName("should set teamId to null when the field is explicitly null")
        void should_set_team_id_to_null_when_explicit_null() {
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":"alice@example.com",
                      "phone":"+33612345678","birthday":"1990-05-15","teamId":null}]
                    """;

            UserImportRow row = sut.parse(bytes(json)).get(0);

            assertThat(row.teamId()).isNull();
        }
    }

    // =========================================================================
    // parse() — rejection cases
    // =========================================================================

    @Nested
    @DisplayName("parse() — invalid input → BadRequestException")
    class ParseInvalid {

        @Test
        @DisplayName("malformed JSON → BadRequestException")
        void should_throw_when_json_is_malformed() {
            assertThatThrownBy(() -> sut.parse(bytes("{not valid json")))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("JSON parse error");
        }

        @Test
        @DisplayName("root is an object, not an array → BadRequestException")
        void should_throw_when_root_is_object_not_array() {
            String json = """
                    {"firstName":"Alice","lastName":"Durand"}
                    """;

            assertThatThrownBy(() -> sut.parse(bytes(json)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("array");
        }

        @Test
        @DisplayName("empty array → BadRequestException")
        void should_throw_when_array_is_empty() {
            assertThatThrownBy(() -> sut.parse(bytes("[]")))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("empty");
        }

        @Test
        @DisplayName("missing required field → BadRequestException mentioning the field name")
        void should_throw_when_required_field_is_missing() {
            // "email" is omitted
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","phone":"+33612345678","birthday":"1990-05-15"}]
                    """;

            assertThatThrownBy(() -> sut.parse(bytes(json)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("email");
        }

        @Test
        @DisplayName("null required field → BadRequestException")
        void should_throw_when_required_field_is_null() {
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":null,"phone":"+33612345678","birthday":"1990-05-15"}]
                    """;

            assertThatThrownBy(() -> sut.parse(bytes(json)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("email");
        }

        @Test
        @DisplayName("blank required field → BadRequestException")
        void should_throw_when_required_field_is_blank() {
            String json = """
                    [{"firstName":"Alice","lastName":"Durand","email":"  ","phone":"+33612345678","birthday":"1990-05-15"}]
                    """;

            assertThatThrownBy(() -> sut.parse(bytes(json)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("email");
        }

        @Test
        @DisplayName("error message should include the 1-based row index of the offending element")
        void should_include_row_index_in_error_message() {
            // second element is missing "phone"
            String json = """
                    [
                      {"firstName":"Alice","lastName":"Durand","email":"alice@example.com","phone":"+33612345678","birthday":"1990-05-15"},
                      {"firstName":"Bob","lastName":"Martin","email":"bob@example.com","birthday":"1985-03-20"}
                    ]
                    """;

            assertThatThrownBy(() -> sut.parse(bytes(json)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Row 2");
        }
    }
}
