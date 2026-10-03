package org.dxc.userservice.user.features.commands.bulk_delete_users.adapter.in.web;

import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersResult;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersResult.BulkDeleteFailure;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.port.in.IBulkDeleteUsersHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link BulkDeleteUsersController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — all users deleted successfully</li>
 *   <li>200 — partial result (some users failed) — still 200, best-effort</li>
 *   <li>400 — {@code userIds} field is empty (Bean Validation)</li>
 *   <li>400 — batch exceeds the configured limit (default 200)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(BulkDeleteUsersController.class)
@DisplayName("POST /api/v1/users/bulk-delete")
class BulkDeleteUsersControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IBulkDeleteUsersHandler handler;

    @MockitoBean
    private IUserRepository userRepository;

    private String bodyWith(UUID... ids) throws Exception {
        return objectMapper.writeValueAsString(new BulkDeleteUsersRequest(Set.of(ids)));
    }

    // =========================================================================
    // Happy path — 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Success {

        @Test
        @DisplayName("all users deleted → 200 with succeeded list, empty failed list")
        void should_return_200_when_all_users_are_deleted() throws Exception {
            UUID id1 = UUID.randomUUID();
            UUID id2 = UUID.randomUUID();
            when(handler.handle(any())).thenReturn(
                    new BulkDeleteUsersResult(2, List.of(id1, id2), List.of()));

            mockMvc.perform(post("/api/v1/users/bulk-delete")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(id1, id2)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(2))
                    .andExpect(jsonPath("$.succeeded", org.hamcrest.Matchers.hasSize(2)))
                    .andExpect(jsonPath("$.failed", org.hamcrest.Matchers.hasSize(0)));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("partial failure → still 200, failed list reflects the outcome")
        void should_return_200_with_partial_failures() throws Exception {
            UUID ok      = UUID.randomUUID();
            UUID missing = UUID.randomUUID();
            when(handler.handle(any())).thenReturn(new BulkDeleteUsersResult(
                    2, List.of(ok), List.of(new BulkDeleteFailure(missing, "User with id=[ " + missing + " ] was not found."))));

            mockMvc.perform(post("/api/v1/users/bulk-delete")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(ok, missing)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.succeeded", org.hamcrest.Matchers.hasSize(1)))
                    .andExpect(jsonPath("$.failed", org.hamcrest.Matchers.hasSize(1)))
                    .andExpect(jsonPath("$.failed[0].userId").value(missing.toString()));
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

            mockMvc.perform(post("/api/v1/users/bulk-delete")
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
            // Default limit is 200 — send 201 distinct IDs
            Set<UUID> ids = new HashSet<>();
            for (int i = 0; i < 201; i++) ids.add(UUID.randomUUID());

            mockMvc.perform(post("/api/v1/users/bulk-delete")
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new BulkDeleteUsersRequest(ids))))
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
            mockMvc.perform(post("/api/v1/users/bulk-delete")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(UUID.randomUUID())))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(post("/api/v1/users/bulk-delete")
                            .with(nonAdminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyWith(UUID.randomUUID())))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
