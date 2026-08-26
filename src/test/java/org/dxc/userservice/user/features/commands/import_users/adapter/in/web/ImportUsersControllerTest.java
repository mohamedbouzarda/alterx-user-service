package org.dxc.userservice.user.features.commands.import_users.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.import_users.adapter.in.parser.CsvUserFileParser;
import org.dxc.userservice.user.features.commands.import_users.adapter.in.parser.JsonUserFileParser;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult.ImportRowFailure;
import org.dxc.userservice.user.features.commands.import_users.application.port.in.IImportUsersHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * MockMvc slice tests for {@link ImportUsersController}.
 *
 * <p>Real parsers are imported so the controller's strategy selection is tested
 * end-to-end without duplicating parser logic. The handler is mocked so tests
 * remain focused on the HTTP / adapter layer.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — successful CSV import</li>
 *   <li>200 — successful JSON import</li>
 *   <li>200 — partial result (some rows failed)</li>
 *   <li>400 — file missing from the request</li>
 *   <li>400 — unsupported file format</li>
 *   <li>400 — row count exceeds the configured limit</li>
 *   <li>400 — handler throws BadRequestException (parse error surfaced)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — non-ADMIN role</li>
 * </ul>
 */
@WebMvcTest(ImportUsersController.class)
@Import({CsvUserFileParser.class, JsonUserFileParser.class})
@DisplayName("POST /api/v1/users/import")
class ImportUsersControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IImportUsersHandler handler;

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static final String VALID_CSV = """
            firstName,lastName,email,phone,birthday,teamId
            Alice,Durand,alice@example.com,+33612345678,1990-05-15,
            Bob,Martin,bob@example.com,+33698765432,1985-03-20,
            """;

    private static final String VALID_JSON = """
            [
              {"firstName":"Alice","lastName":"Durand","email":"alice@example.com","phone":"+33612345678","birthday":"1990-05-15"},
              {"firstName":"Bob","lastName":"Martin","email":"bob@example.com","phone":"+33698765432","birthday":"1985-03-20"}
            ]
            """;

    private static final UUID UID_1 = UUID.fromString("11111111-0000-0000-0000-000000000000");
    private static final UUID UID_2 = UUID.fromString("22222222-0000-0000-0000-000000000000");

    private MockMultipartFile csvFile(String content) {
        return new MockMultipartFile("file", "users.csv", "text/csv",
                content.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile jsonFile(String content) {
        return new MockMultipartFile("file", "users.json", "application/json",
                content.getBytes(StandardCharsets.UTF_8));
    }

    // =========================================================================
    // 200 OK — happy paths
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Success {

        @Test
        @DisplayName("CSV file — all rows succeed → 200 with correct totals")
        void should_return_200_with_totals_for_valid_csv() throws Exception {
            when(handler.handle(any())).thenReturn(
                    new ImportUsersResult(2, List.of(UID_1, UID_2), List.of()));

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(VALID_CSV))
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(2))
                    .andExpect(jsonPath("$.succeeded", hasSize(2)))
                    .andExpect(jsonPath("$.failed", hasSize(0)));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("JSON file — all rows succeed → 200 with correct totals")
        void should_return_200_with_totals_for_valid_json() throws Exception {
            when(handler.handle(any())).thenReturn(
                    new ImportUsersResult(2, List.of(UID_1, UID_2), List.of()));

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(jsonFile(VALID_JSON))
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(2))
                    .andExpect(jsonPath("$.succeeded", hasSize(2)));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("partial result — some rows failed → 200 with failed list in body")
        void should_return_200_with_partial_result() throws Exception {
            ImportRowFailure failure = new ImportRowFailure(2, "User with info=[ bob@example.com ] already exists.");
            when(handler.handle(any())).thenReturn(
                    new ImportUsersResult(2, List.of(UID_1), List.of(failure)));

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(VALID_CSV))
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.succeeded", hasSize(1)))
                    .andExpect(jsonPath("$.failed", hasSize(1)))
                    .andExpect(jsonPath("$.failed[0].rowIndex").value(2))
                    .andExpect(jsonPath("$.failed[0].reason", containsString("already exists")));
        }

        @Test
        @DisplayName("succeeded list should contain the UUIDs returned by the handler")
        void should_include_created_uuids_in_succeeded_list() throws Exception {
            when(handler.handle(any())).thenReturn(
                    new ImportUsersResult(2, List.of(UID_1, UID_2), List.of()));

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(VALID_CSV))
                            .with(adminJwt()))
                    .andExpect(jsonPath("$.succeeded[0]").value(UID_1.toString()))
                    .andExpect(jsonPath("$.succeeded[1]").value(UID_2.toString()));
        }
    }

    // =========================================================================
    // 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request")
    class BadRequest {

        @Test
        @DisplayName("unsupported file extension → 400, handler never called")
        void should_return_400_for_unsupported_format() throws Exception {
            MockMultipartFile xlsxFile = new MockMultipartFile(
                    "file", "users.xlsx", "application/octet-stream",
                    "irrelevant".getBytes(StandardCharsets.UTF_8));

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(xlsxFile)
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message", containsString("Unsupported file format")));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("CSV with wrong header → 400, handler never called")
        void should_return_400_for_csv_with_wrong_header() throws Exception {
            MockMultipartFile bad = csvFile("name,surname,mail\nAlice,Durand,alice@example.com");

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(bad)
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", containsString("header")));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("row count exceeds maxRows → 400, handler never called")
        void should_return_400_when_row_count_exceeds_limit() throws Exception {
            // Build a CSV with 501 data rows (default limit is 500)
            StringBuilder csv = new StringBuilder(
                    "firstName,lastName,email,phone,birthday,teamId\n");
            for (int i = 1; i <= 501; i++) {
                csv.append("Alice,Durand,alice").append(i)
                   .append("@example.com,+33612345678,1990-05-15,\n");
            }

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(csv.toString()))
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", containsString("row limit")));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("handler throws BadRequestException (parse-level error) → 400")
        void should_return_400_when_handler_throws_bad_request_exception() throws Exception {
            when(handler.handle(any()))
                    .thenThrow(new BadRequestException("Simulated parse failure"));

            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(VALID_CSV))
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", containsString("Simulated parse failure")));
        }
    }

    // =========================================================================
    // Security — 401 / 403
    // =========================================================================

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401 Unauthorized")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(VALID_CSV)))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("authenticated but non-ADMIN role → 403 Forbidden")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(multipart("/api/v1/users/import")
                            .file(csvFile(VALID_CSV))
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
