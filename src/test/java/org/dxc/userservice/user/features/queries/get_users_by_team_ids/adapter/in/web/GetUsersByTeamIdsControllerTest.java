package org.dxc.userservice.user.features.queries.get_users_by_team_ids.adapter.in.web;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.in.IGetUsersByTeamIdsHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GetUsersByTeamIdsController.class)
@DisplayName("GET /api/v1/users/by-team-ids")
class GetUsersByTeamIdsControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetUsersByTeamIdsHandler handler;

    private static final UUID TEAM_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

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
                "alice@dxc.com", "+33600000001",
                UserStatus.ACTIVE, Instant.parse("2024-01-01T00:00:00Z"), null,
                "https://storage.example/alice.png", Set.of());
    }

    // =========================================================================
    // 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("valid teamIds → returns paginated list of users")
        void should_return_200_with_users() throws Exception {
            when(handler.handle(any())).thenReturn(pageOf(alice()));

            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .with(userServiceInternalCallerJwt())
                            .param("teamIds", TEAM_ID.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].firstName").value("Alice"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20));

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("optional role filter is forwarded — returns 200 with matching page")
        void should_return_200_with_role_filter() throws Exception {
            when(handler.handle(any())).thenReturn(emptyPage());

            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .with(userServiceInternalCallerJwt())
                            .param("teamIds", TEAM_ID.toString())
                            .param("role", UserRole.CHANGE_LEAD.name()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());
        }

        @Test
        @DisplayName("multiple teamIds accepted — returns 200")
        void should_return_200_with_multiple_team_ids() throws Exception {
            when(handler.handle(any())).thenReturn(pageOf(alice()));

            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .with(userServiceInternalCallerJwt())
                            .param("teamIds", TEAM_ID.toString())
                            .param("teamIds", UUID.randomUUID().toString()))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("custom pagination params are accepted — returns 200")
        void should_return_200_with_custom_pagination() throws Exception {
            when(handler.handle(any())).thenReturn(new PageResult<>(List.of(), 1, 5, 0, 0));

            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .with(userServiceInternalCallerJwt())
                            .param("teamIds", TEAM_ID.toString())
                            .param("page", "1")
                            .param("size", "5"))
                    .andExpect(status().isOk());
        }
    }

    // =========================================================================
    // 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — invalid enum query param")
    class ValidationErrors {

        @Test
        @DisplayName("unknown role value → 400")
        void should_return_400_when_role_is_unknown() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .with(userServiceInternalCallerJwt())
                            .param("teamIds", TEAM_ID.toString())
                            .param("role", "SUPER_ADMIN"))
                    .andExpect(status().isBadRequest());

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
            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .param("teamIds", TEAM_ID.toString()))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("service token without USER_SERVICE_INTERNAL_CALLER role → 403")
        void should_return_403_when_role_is_missing() throws Exception {
            mockMvc.perform(get("/api/v1/users/by-team-ids")
                            .with(missingInternalCallerRoleJwt())
                            .param("teamIds", TEAM_ID.toString()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
