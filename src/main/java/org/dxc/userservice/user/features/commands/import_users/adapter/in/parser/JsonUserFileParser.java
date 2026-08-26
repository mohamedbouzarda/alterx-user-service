package org.dxc.userservice.user.features.commands.import_users.adapter.in.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * JSON implementation of {@link IUserFileParser}.
 *
 * <h3>Expected format</h3>
 * <pre>
 * [
 *   { "firstName":"John", "lastName":"Doe", "email":"john@example.com",
 *     "phone":"+1234567890", "birthday":"1990-01-15",
 *     "teamId":"550e8400-e29b-41d4-a716-446655440000" },
 *   …
 * ]
 * </pre>
 * <ul>
 *   <li>Root element must be a JSON array.</li>
 *   <li>Every object must include the five required fields; {@code teamId} is optional.</li>
 *   <li>Extra fields beyond the known set are ignored.</li>
 * </ul>
 *
 * <p>Uses the Spring-managed {@link ObjectMapper} singleton — thread-safe after
 * configuration and shared across all requests.
 */
@Component
public class JsonUserFileParser implements IUserFileParser {

    private static final String[] REQUIRED_FIELDS =
            {"firstName", "lastName", "email", "phone", "birthday"};

    private final ObjectMapper objectMapper;

    public JsonUserFileParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String fileName) {
        return fileName.toLowerCase().endsWith(".json");
    }

    @Override
    public List<UserImportRow> parse(byte[] content) {
        JsonNode root;
        try {
            root = objectMapper.readTree(content);
        } catch (Exception e) {
            throw new BadRequestException("JSON parse error: " + e.getMessage());
        }

        if (!root.isArray()) {
            throw new BadRequestException(
                    "JSON file must contain a top-level array of user objects.");
        }
        if (root.isEmpty()) {
            throw new BadRequestException("JSON array is empty — no users to import.");
        }

        List<UserImportRow> rows = new ArrayList<>();

        for (int i = 0; i < root.size(); i++) {
            JsonNode node     = root.get(i);
            int      rowIndex = i + 1; // 1-based

            for (String field : REQUIRED_FIELDS) {
                if (!node.has(field) || node.get(field).isNull()
                        || node.get(field).asText().isBlank()) {
                    throw new BadRequestException(
                            "Row " + rowIndex + ": missing required field \"" + field + "\".");
                }
            }

            String teamId = (node.has("teamId") && !node.get("teamId").isNull()
                    && !node.get("teamId").asText().isBlank())
                    ? node.get("teamId").asText().trim() : null;

            rows.add(new UserImportRow(
                    rowIndex,
                    node.get("firstName").asText().trim(),
                    node.get("lastName").asText().trim(),
                    node.get("email").asText().trim(),
                    node.get("phone").asText().trim(),
                    node.get("birthday").asText().trim(),
                    teamId
            ));
        }

        return rows;
    }
}
