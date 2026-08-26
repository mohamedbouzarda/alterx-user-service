package org.dxc.userservice.user.features.commands.revoke_role.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.revoke_role.application.port.in.IRevokeRoleHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link RevokeRoleController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>204 — happy path</li>
 *   <li>400 — unknown enum value in {role} path variable</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>422 — handler throws {@link InvalidEntityStateTransitionException}
 *             (user does not hold the role)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(RevokeRoleController.class)
@DisplayName("DELETE /api/v1/users/{id}/roles/{role}")
class RevokeRoleControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IRevokeRoleHandler handler;

    private static final UUID USER_ID =
            UUID.fromString("33333333-3333-3333-3333-333333333333");

    // =========================================================================
    // Happy path — 204 No Content
    // =========================================================================

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("revokes CHANGE_LEAD role, returns 204")
        void should_return_204_when_role_is_revoked() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(delete("/api/v1/users/{id}/roles/{role}",
                            USER_ID, UserRole.CHANGE_LEAD)
                            .with(adminJwt()))
                    .andExpect(status().isNoContent());

            verify(handler).handle(any());
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — invalid path variable")
    class ValidationErrors {

        @Test
        @DisplayName("unknown role in path → 400 (MethodArgumentTypeMismatchException)")
        void should_return_400_when_role_path_variable_is_unknown() throws Exception {
            mockMvc.perform(delete("/api/v1/users/{id}/roles/{role}",
                            USER_ID, "SUPER_ADMIN")
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verifyNoInteractions(handler);
        }
    }

    // =========================================================================
    // Not found — 404
    // =========================================================================

    @Nested
    @DisplayName("404 Not Found")
    class NotFound {

        @Test
        @DisplayName("handler throws ResourceNotFoundException → 404")
        void should_return_404_when_user_does_not_exist() throws Exception {
            doThrow(new ResourceNotFoundException("User", USER_ID))
                    .when(handler).handle(any());

            mockMvc.perform(delete("/api/v1/users/{id}/roles/{role}",
                            USER_ID, UserRole.TEAM_LEAD)
                            .with(adminJwt()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    // =========================================================================
    // Business rule violation — 422 Unprocessable Entity
    // =========================================================================

    @Nested
    @DisplayName("422 Unprocessable Entity — user does not hold the role")
    class BusinessRuleViolations {

        @Test
        @DisplayName("user does not hold CHANGE_LEAD → 422")
        void should_return_422_when_user_does_not_hold_the_role() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "User does not hold role CHANGE_LEAD."))
                    .when(handler).handle(any());

            mockMvc.perform(delete("/api/v1/users/{id}/roles/{role}",
                            USER_ID, UserRole.CHANGE_LEAD)
                            .with(adminJwt()))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message", containsString("CHANGE_LEAD")));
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
            mockMvc.perform(delete("/api/v1/users/{id}/roles/{role}",
                    USER_ID, UserRole.CHANGE_LEAD))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(delete("/api/v1/users/{id}/roles/{role}",
                            USER_ID, UserRole.CHANGE_LEAD)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
