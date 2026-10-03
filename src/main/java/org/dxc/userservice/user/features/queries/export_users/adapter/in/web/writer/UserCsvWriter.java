package org.dxc.userservice.user.features.queries.export_users.adapter.in.web.writer;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

/**
 * Serializes {@link UserExportRow}s to CSV (RFC 4180) — the wire-format
 * concern lives in this adapter, not the application layer, mirroring how
 * CSV *parsing* for imports lives in {@code CsvUserFileParser} rather than
 * in {@code ImportUsersHandler}.
 *
 * <p>No external CSV library — same hand-rolled-but-spec-compliant approach
 * already used for import, kept minimal since the row shape is fixed and
 * small.
 */
@Component
public class UserCsvWriter {

    private static final String[] HEADER =
            {"firstName", "lastName", "email", "phone", "status", "team", "roles"};

    public byte[] write(List<UserExportRow> rows) {
        StringBuilder csv = new StringBuilder();
        csv.append(String.join(",", HEADER)).append("\r\n");

        for (UserExportRow row : rows) {
            csv.append(field(row.firstName())).append(',')
               .append(field(row.lastName())).append(',')
               .append(field(row.email())).append(',')
               .append(field(row.phone())).append(',')
               .append(field(row.status() != null ? row.status().name() : "")).append(',')
               .append(field(row.teamName() != null ? row.teamName() : "")).append(',')
               .append(field(rolesToString(row.roles())))
               .append("\r\n");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(csv.toString().getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private String rolesToString(java.util.Set<UserRole> roles) {
        if (roles == null || roles.isEmpty())
            return "";
        return roles.stream()
                .map(Enum::name)
                .sorted(Comparator.naturalOrder())
                .reduce((a, b) -> a + "; " + b)
                .orElse("");
    }

    /** Quotes a field per RFC 4180 whenever it contains a comma, quote, or newline. */
    private String field(String value) {
        if (value == null)
            return "";
        boolean needsQuoting = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        if (!needsQuoting)
            return value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
