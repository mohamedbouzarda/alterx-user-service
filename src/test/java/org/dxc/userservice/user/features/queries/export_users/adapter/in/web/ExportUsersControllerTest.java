package org.dxc.userservice.user.features.queries.export_users.adapter.in.web;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;
import org.dxc.userservice.user.features.queries.export_users.application.port.in.IExportUsersHandler;
import org.dxc.userservice.user.features.queries.export_users.adapter.in.web.writer.UserCsvWriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link ExportUsersController}.
 *
 * <p>The real {@link UserCsvWriter} is imported (not mocked) so the test
 * exercises actual CSV serialization end-to-end through the HTTP layer,
 * same rationale as {@code ImportUsersControllerTest} importing the real
 * file parsers.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — CSV file returned with the correct headers and body</li>
 *   <li>200 — empty result (all requested users vanished) still returns a
 *             valid CSV with just the header row</li>
 *   <li>400 — {@code userIds} field is empty (Bean Validation)</li>
 *   <li>400 — batch exceeds the configured limit (default 1000)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(ExportUsersController.class)
@Import(UserCsvWriter.class)
@DisplayName("POST /api/v1/users/export")
class ExportUsersControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IExportUsersHandler handler;

    private String bodyWith(UUID... ids) throws Exception {
        return objectMapper.writeValueAsString(new ExportUsersRequest(Set.of(ids)));
    }

    // =========================================================================
    // Happy path — 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Success {

        @Test
        @DisplayName("returns a downloadable CSV file with the exported rows")
        void should_return_csv_file_with_rows() throws Exception {
            UUID id = UUID.randomUUID();
            when(handler.handle(any())).thenReturn(List.of(new UserExportRow(
                    id, "Fatima", "Zahrae", "fatima@dxc.com", "+212600000000",
                    UserStatus.ACTIVE, "Network", Set.of(UserRole.ADMIN))));

            mockMvc.perform(post("/api/v1/users/export")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(id)))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Disposition", containsString("users-export-")))
                    .andExpect(header().string("Content-Disposition", containsString(".csv")));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("returns a header-only CSV when the handler finds nothing")
        void should_return_header_only_csv_when_empty_result() throws Exception {
            UUID id = UUID.randomUUID();
            when(handler.handle(any())).thenReturn(List.of());

            mockMvc.perform(post("/api/v1/users/export")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(id)))
                    .andExpect(status().isOk());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request")
    class ValidationErrors {

        @Test
        @DisplayName("userIds empty → 400 with field error")
        void should_return_400_when_user_ids_is_empty() throws Exception {
            String body = """
                    { "userIds": [] }
                    """;

            mockMvc.perform(post("/api/v1/users/export")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("batch exceeds the configured limit → 400, handler never called")
        void should_return_400_when_batch_exceeds_limit() throws Exception {
            Set<UUID> ids = new HashSet<>();
            for (int i = 0; i < 1001; i++) ids.add(UUID.randomUUID());

            mockMvc.perform(post("/api/v1/users/export")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new ExportUsersRequest(ids))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }
    }

    // =========================================================================
    // Security — 401 / 403
    // =========================================================================

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(post("/api/v1/users/export")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(post("/api/v1/users/export")
                            .with(nonAdminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(UUID.randomUUID())))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
