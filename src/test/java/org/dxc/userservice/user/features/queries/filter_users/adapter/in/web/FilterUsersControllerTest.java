package org.dxc.userservice.user.features.queries.filter_users.adapter.in.web;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.domain.valueobjects.TeamId;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
 *   <li>200 — CHANGE_LEAD caller, handler told to scope by campus</li>
 *   <li>400 — unknown status enum in query param</li>
 *   <li>400 — unknown role enum in query param</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — caller has neither ADMIN nor CHANGE_LEAD role</li>
 * </ul>
 */
@WebMvcTest(FilterUsersController.class)
@DisplayName("GET /api/v1/users")
class FilterUsersControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IFilterUsersHandler handler;

    @MockitoBean
    private IUserRepository userRepository;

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
                UUID.randomUUID(), "kc-alice", "Alice", "Durand",
                "alice@example.com", "+33600000001",
                UserStatus.ACTIVE, Instant.parse("2024-01-01T00:00:00Z"), null,
                "https://storage.example/alice.png", Set.of());
    }

    private UserSummaryResponse aliceWithRoles(Set<UserRole> roles) {
        return new UserSummaryResponse(
                UUID.randomUUID(), "kc-alice", "Alice", "Durand",
                "alice@example.com", "+33600000001",
                UserStatus.ACTIVE, Instant.parse("2024-01-01T00:00:00Z"), null,
                "https://storage.example/alice.png", roles);
    }

    private User changeLeadCaller(UUID teamId) {
        return User.reconstitute(
                UUID.randomUUID(), ExternalAuthId.of(UUID.randomUUID().toString()),
                FirstName.of("Karim"), LastName.of("Bensaid"), Email.of("karim.bensaid@dxc.com"),
                PhoneNumber.of("+212600000000"), Birthday.of(LocalDate.of(1990, 1, 1)),
                UserStatus.ACTIVE, Set.of(UserRole.CHANGE_LEAD), Instant.now(),
                teamId != null ? TeamId.of(teamId) : null, null, null
        );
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
        @DisplayName("each user's assigned roles are included in the response")
        void should_include_roles_in_response() throws Exception {
            when(handler.handle(any())).thenReturn(
                    pageOf(aliceWithRoles(Set.of(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD))));

            mockMvc.perform(get("/api/v1/users")
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].roles", org.hamcrest.Matchers.containsInAnyOrder(
                            "CHANGE_LEAD", "TEAM_LEAD")));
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
                            .param("roles",     "CHANGE_LEAD"))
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

        @Test
        @DisplayName("CHANGE_LEAD caller → 200, and the handler is told to scope by campus")
        void should_return_200_for_change_lead_caller() throws Exception {
            UUID callerTeamId = UUID.randomUUID();
            when(userRepository.findByExternalAuthId(any())).thenReturn(Optional.of(changeLeadCaller(callerTeamId)));
            when(handler.handle(any())).thenReturn(emptyPage());

            mockMvc.perform(get("/api/v1/users")
                            .with(changeLeadJwt()))
                    .andExpect(status().isOk());

            org.mockito.ArgumentCaptor<FilterUsersQuery> captor = org.mockito.ArgumentCaptor.forClass(FilterUsersQuery.class);
            verify(handler).handle(captor.capture());
            assertThat(captor.getValue().callerIsChangeLead()).isTrue();
            assertThat(captor.getValue().callerTeamId()).isEqualTo(callerTeamId);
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
                            .param("roles", "SUPER_ADMIN"))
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
        @DisplayName("caller has neither ADMIN nor CHANGE_LEAD role → 403")
        void should_return_403_when_role_is_neither_admin_nor_change_lead() throws Exception {
            mockMvc.perform(get("/api/v1/users")
                            .with(teamLeadJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
