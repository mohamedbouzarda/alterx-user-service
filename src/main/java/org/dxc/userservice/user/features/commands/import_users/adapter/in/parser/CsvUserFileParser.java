package org.dxc.userservice.user.features.commands.import_users.adapter.in.parser;

import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * CSV implementation of {@link IUserFileParser}.
 *
 * <h3>Expected format</h3>
 * <pre>
 * firstName,lastName,email,phone,birthday,teamId
 * John,Doe,john.doe@example.com,+1234567890,1990-01-15,
 * Jane,"Doe, Jr.",jane@example.com,+0987654321,1995-06-30,550e8400-e29b-41d4-a716-446655440000
 * </pre>
 * <ul>
 *   <li>First line must be the header; column names are validated.</li>
 *   <li>Blank lines are skipped silently.</li>
 *   <li>{@code teamId} column is required in the header but may be left blank per row
 *       to indicate no team assignment.</li>
 *   <li>Double-quoted fields (RFC 4180) are supported — commas inside quotes
 *       are preserved; {@code ""} inside a quoted field is treated as a literal
 *       double-quote.</li>
 * </ul>
 */
@Component
public class CsvUserFileParser implements IUserFileParser {

    private static final String[] EXPECTED_HEADER =
            {"firstName", "lastName", "email", "phone", "birthday", "teamId"};

    @Override
    public boolean supports(String fileName) {
        return fileName.toLowerCase().endsWith(".csv");
    }

    @Override
    public List<UserImportRow> parse(byte[] content) {
        String   text  = new String(content, StandardCharsets.UTF_8).stripLeading();
        String[] lines = text.split("\\r?\\n", -1);

        if (lines.length == 0 || (lines.length == 1 && lines[0].isBlank())) {
            throw new BadRequestException("CSV file is empty.");
        }

        // ── header validation ─────────────────────────────────────────────────
        String[] header = parseLine(lines[0]);
        for (int i = 0; i < header.length; i++) header[i] = header[i].trim();

        if (!Arrays.equals(header, EXPECTED_HEADER)) {
            throw new BadRequestException(
                    "Invalid CSV header. Expected: " + String.join(",", EXPECTED_HEADER) +
                    " — found: " + String.join(",", header));
        }

        // ── data rows ─────────────────────────────────────────────────────────
        List<UserImportRow> rows = new ArrayList<>();

        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;

            String[] fields = parseLine(lines[i]);
            if (fields.length != EXPECTED_HEADER.length) {
                throw new BadRequestException(
                        "Row " + (i + 1) + " has " + fields.length +
                        " column(s), expected " + EXPECTED_HEADER.length + ".");
            }

            rows.add(new UserImportRow(
                    i,                    // rowIndex: header = row 0, first data row = row 1
                    fields[0].trim(),
                    fields[1].trim(),
                    fields[2].trim(),
                    fields[3].trim(),
                    fields[4].trim(),
                    fields[5].trim().isEmpty() ? null : fields[5].trim()
            ));
        }

        if (rows.isEmpty()) {
            throw new BadRequestException("CSV file contains a header but no data rows.");
        }

        return rows;
    }

    // ── RFC 4180 field parser ─────────────────────────────────────────────────

    private String[] parseLine(String line) {
        List<String> fields   = new ArrayList<>();
        boolean      inQuotes = false;
        StringBuilder field   = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString());
        return fields.toArray(new String[0]);
    }
}
