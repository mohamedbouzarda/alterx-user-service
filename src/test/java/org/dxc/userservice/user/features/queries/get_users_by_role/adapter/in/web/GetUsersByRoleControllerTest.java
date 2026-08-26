package org.dxc.userservice.user.features.queries.get_users_by_role.adapter.in.web;

import org.dxc.userservice.seedwork.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in.IGetUsersByRoleHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link GetUsersByRoleController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — page returned (no status filter)</li>
 *   <li>200 — page returned with optional {@code status} filter</li>
 *   <li>400 — unknown role enum in path variable</li>
 *   <li>400 — unknown status enum in {@code status} query param</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(GetUsersByRoleController.class)
@DisplayName("GET /api/v1/users/by-role/{role}")
class GetUsersByRoleControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetUsersByRoleHandler handler;

    // ── Fixture ───────────────────────────────────────────────────────────────

    private PageResult<UserSummaryResponse> singleItemPage() {
        UserSummaryResponse summary = new UserSummaryResponse(
                UUID.randomUUID(), "Alice", "Durand",
                "alice@example.com", "+33600000001",
                UserStatus.ACTIVE, Instant.parse("2024-01-01T00:00:00Z"), null);
        return new PageResult<>(List.of(summary), 0, 20, 1, 1);
    }

    private PageResult<UserSummaryResponse> emptyPage() {
        return new PageResult<>(List.of(), 0, 20, 0, 0);
    }

    // =========================================================================
    // Happy path — 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("returns page of CHANGE_LEAD users with pagination metadata")
        void should_return_200_with_page() throws Exception {
            when(handler.handle(any())).thenReturn(singleItemPage());

            mockMvc.perform(get("/api/v1/users/by-role/{role}", UserRole.CHANGE_LEAD)
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content[0].firstName").value("Alice"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.page").value(0));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("optional status filter is forwarded to handler, returns 200")
        void should_return_200_with_status_filter() throws Exception {
            when(handler.handle(any())).thenReturn(emptyPage());

            mockMvc.perform(get("/api/v1/users/by-role/{role}", UserRole.CHANGE_LEAD)
                            .with(adminJwt())
                            .param("status", "INACTIVE"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — invalid enum parameters")
    class ValidationErrors {

        @Test
        @DisplayName("unknown role in path → 400")
        void should_return_400_when_role_is_unknown() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-role/{role}", "SUPER_ADMIN")
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("unknown status query param → 400")
        void should_return_400_when_status_param_is_unknown() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-role/{role}", UserRole.CHANGE_LEAD)
                            .with(adminJwt())
                            .param("status", "BANNED"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("sortBy not in the whitelist → 400 (CVE-2024-49203 mitigation)")
        void should_return_400_when_sort_field_is_not_whitelisted() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-role/{role}", UserRole.CHANGE_LEAD)
                            .with(adminJwt())
                            .param("sortBy", "id; DROP TABLE users"))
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
            mockMvc.perform(get("/api/v1/users/by-role/{role}", UserRole.CHANGE_LEAD))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-role/{role}", UserRole.CHANGE_LEAD)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
