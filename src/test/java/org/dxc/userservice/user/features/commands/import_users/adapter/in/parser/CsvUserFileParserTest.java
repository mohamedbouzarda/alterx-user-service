package org.dxc.userservice.user.features.commands.import_users.adapter.in.parser;

import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CsvUserFileParser")
class CsvUserFileParserTest {

    private CsvUserFileParser sut;

    @BeforeEach
    void setUp() {
        sut = new CsvUserFileParser();
    }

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
        @DisplayName("returns true for .csv filename")
        void should_support_csv_extension() {
            assertThat(sut.supports("users.csv")).isTrue();
        }

        @Test
        @DisplayName("returns true regardless of case")
        void should_support_csv_extension_case_insensitive() {
            assertThat(sut.supports("USERS.CSV")).isTrue();
        }

        @Test
        @DisplayName("returns false for .json filename")
        void should_not_support_json_extension() {
            assertThat(sut.supports("users.json")).isFalse();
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
    @DisplayName("parse() — valid CSV")
    class ParseValid {

        @Test
        @DisplayName("should return one row per data line")
        void should_return_one_row_per_data_line() {
            String csv = """
                    firstName,lastName,email,phone,birthday,teamId
                    Alice,Durand,alice@example.com,+33612345678,1990-05-15,
                    Bob,Martin,bob@example.com,+33698765432,1985-03-20,
                    """;

            List<UserImportRow> rows = sut.parse(bytes(csv));

            assertThat(rows).hasSize(2);
        }

        @Test
        @DisplayName("should map all required fields correctly when teamId column is blank")
        void should_map_all_fields_correctly() {
            String csv = """
                    firstName,lastName,email,phone,birthday,teamId
                    Alice,Durand,alice@example.com,+33612345678,1990-05-15,
                    """;

            UserImportRow row = sut.parse(bytes(csv)).get(0);

            assertThat(row.firstName()).isEqualTo("Alice");
            assertThat(row.lastName()).isEqualTo("Durand");
            assertThat(row.email()).isEqualTo("alice@example.com");
            assertThat(row.phone()).isEqualTo("+33612345678");
            assertThat(row.birthday()).isEqualTo("1990-05-15");
            assertThat(row.teamId()).isNull();
        }

        @Test
        @DisplayName("should parse teamId when a valid UUID is provided in the column")
        void should_parse_team_id_when_provided() {
            UUID teamId = UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee");
            String csv = "firstName,lastName,email,phone,birthday,teamId\n" +
                         "Alice,Durand,alice@example.com,+33612345678,1990-05-15," + teamId + "\n";

            UserImportRow row = sut.parse(bytes(csv)).get(0);

            assertThat(row.teamId()).isEqualTo(teamId.toString());
        }

        @Test
        @DisplayName("should assign rowIndex starting at 1 for the first data row")
        void should_assign_row_index_starting_at_1() {
            String csv = """
                    firstName,lastName,email,phone,birthday,teamId
                    Alice,Durand,alice@example.com,+33612345678,1990-05-15,
                    Bob,Martin,bob@example.com,+33698765432,1985-03-20,
                    """;

            List<UserImportRow> rows = sut.parse(bytes(csv));

            assertThat(rows.get(0).rowIndex()).isEqualTo(1);
            assertThat(rows.get(1).rowIndex()).isEqualTo(2);
        }

        @Test
        @DisplayName("should silently skip blank lines")
        void should_skip_blank_lines() {
            String csv = "firstName,lastName,email,phone,birthday,teamId\n" +
                         "Alice,Durand,alice@example.com,+33612345678,1990-05-15,\n" +
                         "\n" +
                         "Bob,Martin,bob@example.com,+33698765432,1985-03-20,\n";

            List<UserImportRow> rows = sut.parse(bytes(csv));

            assertThat(rows).hasSize(2);
        }

        @Test
        @DisplayName("should handle double-quoted fields containing commas")
        void should_handle_quoted_fields_with_commas() {
            String csv = """
                    firstName,lastName,email,phone,birthday,teamId
                    Alice,"Durand, Jr.",alice@example.com,+33612345678,1990-05-15,
                    """;

            UserImportRow row = sut.parse(bytes(csv)).get(0);

            assertThat(row.lastName()).isEqualTo("Durand, Jr.");
        }

        @Test
        @DisplayName("should handle escaped double-quotes inside quoted fields")
        void should_handle_escaped_double_quotes() {
            String csv = """
                    firstName,lastName,email,phone,birthday,teamId
                    Alice,"O""Brien",alice@example.com,+33612345678,1990-05-15,
                    """;

            UserImportRow row = sut.parse(bytes(csv)).get(0);

            assertThat(row.lastName()).isEqualTo("O\"Brien");
        }
    }

    // =========================================================================
    // parse() — rejection cases
    // =========================================================================

    @Nested
    @DisplayName("parse() — invalid input → BadRequestException")
    class ParseInvalid {

        @Test
        @DisplayName("empty file → BadRequestException")
        void should_throw_when_file_is_empty() {
            assertThatThrownBy(() -> sut.parse(bytes("")))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("empty");
        }

        @Test
        @DisplayName("wrong header → BadRequestException mentioning expected header")
        void should_throw_when_header_is_wrong() {
            String csv = "name,surname,mail,tel,dob,team\nAlice,Durand,alice@example.com,+33612345678,1990-05-15,";

            assertThatThrownBy(() -> sut.parse(bytes(csv)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("header");
        }

        @Test
        @DisplayName("old 5-column header without teamId → BadRequestException mentioning expected header")
        void should_throw_when_teamId_column_is_missing_from_header() {
            String csv = "firstName,lastName,email,phone,birthday\n" +
                         "Alice,Durand,alice@example.com,+33612345678,1990-05-15\n";

            assertThatThrownBy(() -> sut.parse(bytes(csv)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("header");
        }

        @Test
        @DisplayName("header only (no data rows) → BadRequestException")
        void should_throw_when_only_header_present() {
            String csv = "firstName,lastName,email,phone,birthday,teamId\n";

            assertThatThrownBy(() -> sut.parse(bytes(csv)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("data rows");
        }

        @Test
        @DisplayName("row with wrong column count → BadRequestException mentioning the row number")
        void should_throw_when_row_has_wrong_column_count() {
            String csv = """
                    firstName,lastName,email,phone,birthday,teamId
                    Alice,Durand,alice@example.com
                    """;

            assertThatThrownBy(() -> sut.parse(bytes(csv)))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Row 2");
        }
    }
}
