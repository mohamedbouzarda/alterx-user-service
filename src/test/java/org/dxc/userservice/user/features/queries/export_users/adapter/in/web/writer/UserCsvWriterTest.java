package org.dxc.userservice.user.features.queries.export_users.adapter.in.web.writer;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserCsvWriter")
class UserCsvWriterTest {

    private final UserCsvWriter sut = new UserCsvWriter();

    @Test
    @DisplayName("should write the header row even when there are no rows")
    void should_write_header_for_empty_list() {
        String csv = new String(sut.write(List.of()), StandardCharsets.UTF_8);

        assertThat(csv).isEqualTo("firstName,lastName,email,phone,status,team,roles\r\n");
    }

    @Test
    @DisplayName("should write one CSV line per row with roles joined and sorted")
    void should_write_one_line_per_row() {
        UserExportRow row = new UserExportRow(
                UUID.randomUUID(), "Fatima", "Zahrae", "fatima@dxc.com", "+212600000000",
                UserStatus.ACTIVE, "Network", Set.of(UserRole.TEAM_LEAD, UserRole.ADMIN));

        String csv = new String(sut.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(csv).isEqualTo(
                "firstName,lastName,email,phone,status,team,roles\r\n"
                + "Fatima,Zahrae,fatima@dxc.com,+212600000000,ACTIVE,Network,ADMIN; TEAM_LEAD\r\n");
    }

    @Test
    @DisplayName("should quote a field containing a comma")
    void should_quote_field_with_comma() {
        UserExportRow row = new UserExportRow(
                UUID.randomUUID(), "Fatima", "Zahrae, Jr.", "fatima@dxc.com", "+212600000000",
                UserStatus.ACTIVE, null, Set.of());

        String csv = new String(sut.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"Zahrae, Jr.\"");
    }

    @Test
    @DisplayName("should escape a double quote inside a field")
    void should_escape_double_quote() {
        UserExportRow row = new UserExportRow(
                UUID.randomUUID(), "Fati\"ma", "Zahrae", "fatima@dxc.com", "+212600000000",
                UserStatus.ACTIVE, null, Set.of());

        String csv = new String(sut.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(csv).contains("\"Fati\"\"ma\"");
    }

    @Test
    @DisplayName("should leave team blank when null")
    void should_leave_team_blank_when_null() {
        UserExportRow row = new UserExportRow(
                UUID.randomUUID(), "Fatima", "Zahrae", "fatima@dxc.com", "+212600000000",
                UserStatus.ACTIVE, null, Set.of());

        String csv = new String(sut.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(csv).isEqualTo(
                "firstName,lastName,email,phone,status,team,roles\r\n"
                + "Fatima,Zahrae,fatima@dxc.com,+212600000000,ACTIVE,,\r\n");
    }
}
