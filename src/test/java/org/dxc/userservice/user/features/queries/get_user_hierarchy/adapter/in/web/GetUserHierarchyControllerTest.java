package org.dxc.userservice.user.features.queries.get_user_hierarchy.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.in.IGetUserHierarchyHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserHierarchyResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GetUserHierarchyController.class)
@DisplayName("GET /api/v1/users/{id}/hierarchy")
class GetUserHierarchyControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetUserHierarchyHandler handler;

    private static final UUID USER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID TEAM_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    private UserHierarchyResponse stubHierarchy() {
        TeamHierarchyResponse hierarchy = new TeamHierarchyResponse(
                TEAM_ID,           "Engineering",
                UUID.randomUUID(), "R&D",
                UUID.randomUUID(), "HQ",
                UUID.randomUUID(), "Acme Corp",
                UUID.randomUUID(), "Casablanca",
                UUID.randomUUID(), "Morocco"
        );
        return new UserHierarchyResponse(USER_ID, hierarchy);
    }

    // =========================================================================
    // 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Ok {

        @Test
        @DisplayName("should return 200 with userId and hierarchy when user has a team")
        void should_return_200_with_hierarchy() throws Exception {
            when(handler.handle(any())).thenReturn(stubHierarchy());

            mockMvc.perform(get("/api/v1/users/{id}/hierarchy", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.userId", is(USER_ID.toString())))
                    .andExpect(jsonPath("$.hierarchy.teamName", is("Engineering")))
                    .andExpect(jsonPath("$.hierarchy.companyName", is("Acme Corp")))
                    .andExpect(jsonPath("$.hierarchy.countryName", is("Morocco")));

            verify(handler).handle(any());
        }
    }

    // =========================================================================
    // 404 Not Found
    // =========================================================================

    @Nested
    @DisplayName("404 Not Found")
    class NotFound {

        @Test
        @DisplayName("should return 404 when user does not exist")
        void should_return_404_when_user_not_found() throws Exception {
            when(handler.handle(any()))
                    .thenThrow(new ResourceNotFoundException("User", USER_ID));

            mockMvc.perform(get("/api/v1/users/{id}/hierarchy", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status", is(404)));
        }

        @Test
        @DisplayName("should return 404 when user has no team assigned")
        void should_return_404_when_user_has_no_team() throws Exception {
            when(handler.handle(any()))
                    .thenThrow(new ResourceNotFoundException(
                            "User " + USER_ID + " has no team assigned"));

            mockMvc.perform(get("/api/v1/users/{id}/hierarchy", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNotFound());
        }
    }

    // =========================================================================
    // Security
    // =========================================================================

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401 Unauthorized")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(get("/api/v1/users/{id}/hierarchy", USER_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("authenticated but non-ADMIN role → 403 Forbidden")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(get("/api/v1/users/{id}/hierarchy", USER_ID)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
