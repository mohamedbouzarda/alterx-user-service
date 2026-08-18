package org.dxc.userservice.user.features.queries.get_user_access_context.adapter.in.web;

import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.in.IGetUserAccessContextHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GetUserAccessContextController.class)
@DisplayName("GET /users/{id}/access-context")
class GetUserAccessContextControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IGetUserAccessContextHandler handler;

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    // =========================================================================
    // 200 OK
    // =========================================================================

    @Nested
    @DisplayName("200 OK")
    class Found {

        @Test
        @DisplayName("existing user → returns access context")
        void should_return_200_with_access_context() throws Exception {
            when(handler.handle(any())).thenReturn(Optional.of(
                    new UserAccessContextResponse(USER_ID, true, Set.of("TEAM_LEAD"))));

            mockMvc.perform(get("/users/{id}/access-context", USER_ID)
                            .with(userServiceInternalCallerJwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(USER_ID.toString()))
                    .andExpect(jsonPath("$.active").value(true))
                    .andExpect(jsonPath("$.roles[0]").value("TEAM_LEAD"));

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
        @DisplayName("unknown user → 404")
        void should_return_404_when_user_missing() throws Exception {
            when(handler.handle(any())).thenReturn(Optional.empty());

            mockMvc.perform(get("/users/{id}/access-context", USER_ID)
                            .with(userServiceInternalCallerJwt()))
                    .andExpect(status().isNotFound());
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
            mockMvc.perform(get("/users/{id}/access-context", USER_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("service token without USER-SERVICE-INTERNAL-CALLER role → 403")
        void should_return_403_when_role_is_missing() throws Exception {
            mockMvc.perform(get("/users/{id}/access-context", USER_ID)
                            .with(missingInternalCallerRoleJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
