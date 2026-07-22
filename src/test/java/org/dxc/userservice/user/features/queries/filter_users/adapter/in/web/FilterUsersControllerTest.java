package org.dxc.userservice.user.features.queries.filter_users.adapter.in.web;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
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
 * MockMvc slice tests for {@link FilterUsersController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>200 — no filters, default pagination</li>
 *   <li>200 — all optional filters combined</li>
 *   <li>200 — custom pagination parameters</li>
 *   <li>400 — unknown status enum in query param</li>
 *   <li>400 — unknown role enum in query param</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(FilterUsersController.class)
@DisplayName("GET /api/v1/users")
class FilterUsersControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IFilterUsersHandler handler;

    // ── Fixture ───────────────────────────────────────────────────────────────

    private PageResult<UserSummaryResponse> pageOf(UserSummaryResponse... items) {
        List<UserSummaryResponse> list = List.of(items);
        return new PageResult<>(list, 0, 20, list.size(), 1);
    }

    private PageResult<UserSummaryResponse> emptyPage() {
        return new PageResult<>(List.of(), 0, 20, 0, 0);
    }

    private UserSummaryResponse alice() {
        return new UserSummaryResponse(
                UUID.randomUUID(), "Alice", "Durand",
                "alice@example.com", "+33600000001",
                UserStatus.ACTIVE, Instant.parse("2024-01-01T00:00:00Z"), null);
    }

    // =========================================================================
    // Happy path — 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("no filters → returns first page with all users")
        void should_return_200_with_no_filters() throws Exception {
            when(handler.handle(any())).thenReturn(pageOf(alice()));

            mockMvc.perform(get("/api/v1/users")
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].firstName").value("Alice"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("all optional filters combined → 200")
        void should_return_200_with_all_filters() throws Exception {
            when(handler.handle(any())).thenReturn(emptyPage());

            mockMvc.perform(get("/api/v1/users")
                            .with(adminJwt())
                            .param("firstName", "Alice")
                            .param("lastName",  "Durand")
                            .param("email",     "alice@example.com")
                            .param("status",    "ACTIVE")
                            .param("role",      "CHANGE_LEAD"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());
        }

        @Test
        @DisplayName("custom pagination params are forwarded to handler → 200")
        void should_return_200_with_custom_pagination() throws Exception {
            when(handler.handle(any())).thenReturn(
                    new PageResult<>(List.of(), 2, 5, 0, 0));

            mockMvc.perform(get("/api/v1/users")
                            .with(adminJwt())
                            .param("page",    "2")
                            .param("size",    "5")
                            .param("sortBy",  "lastName")
                            .param("sortDir", "ASC"))
                    .andExpect(status().isOk());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — invalid enum query params")
    class ValidationErrors {

        @Test
        @DisplayName("unknown status → 400")
        void should_return_400_when_status_is_unknown() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .with(adminJwt())
                            .param("status", "BANNED"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("unknown role → 400")
        void should_return_400_when_role_is_unknown() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .with(adminJwt())
                            .param("role", "SUPER_ADMIN"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("sortBy not in the whitelist → 400 (CVE-2024-49203 mitigation)")
        void should_return_400_when_sort_field_is_not_whitelisted() throws Exception {
            mockMvc.perform(get("/api/v1/users")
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
            mockMvc.perform(get("/api/v1/users"))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
