package org.dxc.userservice.user.features.commands.assign_role.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.assign_role.application.port.in.IAssignRoleHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Set;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link AssignRoleController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>204 — happy path, single role assigned successfully</li>
 *   <li>204 — happy path, multiple roles assigned in one request</li>
 *   <li>400 — {@code roles} field is empty (Bean Validation)</li>
 *   <li>400 — {@code roles} contains an unknown enum constant</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>422 — handler throws {@link InvalidEntityStateTransitionException}
 *             (user already holds a role, or account is INACTIVE)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(AssignRoleController.class)
@DisplayName("POST /api/v1/users/{id}/roles")
class AssignRoleControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IAssignRoleHandler handler;

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static final UUID USER_ID =
            UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

    private String validBody(UserRole... roles) throws Exception {
        return objectMapper.writeValueAsString(new AssignRoleRequest(Set.of(roles)));
    }

    // =========================================================================
    // Happy path — 204 No Content
    // =========================================================================

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("assigns CHANGE_LEAD role, returns 204 with no body")
        void should_return_204_when_role_is_assigned() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.CHANGE_LEAD)))
                    .andExpect(status().isNoContent());

            verify(handler).handle(any());
        }

        @Test
        @DisplayName("assigns multiple compatible roles in a single request, returns 204 with no body")
        void should_return_204_when_multiple_roles_are_assigned() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD)))
                    .andExpect(status().isNoContent());

            verify(handler).handle(argThat(command ->
                    command.roles().equals(Set.of(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD))));
        }
    }

    // =========================================================================
    // Validation — 400 Bad Request
    // =========================================================================

    @Nested
    @DisplayName("400 Bad Request — Bean Validation")
    class ValidationErrors {

        @Test
        @DisplayName("roles field empty → 400 with field error")
        void should_return_400_when_roles_is_empty() throws Exception {
            String body = """
                    { "roles": [] }
                    """;

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errors", org.hamcrest.Matchers.hasItem(
                            containsString("roles"))));

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("unknown role value → 400 (Jackson deserialization failure)")
        void should_return_400_when_role_is_unknown_enum_value() throws Exception {
            String body = """
                    { "roles": ["SUPER_ADMIN"] }
                    """;

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());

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
        @DisplayName("handler throws ResourceNotFoundException → 404 with message")
        void should_return_404_when_user_does_not_exist() throws Exception {
            doThrow(new ResourceNotFoundException("User", USER_ID))
                    .when(handler).handle(any());

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.TEAM_LEAD)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message",
                            containsString(USER_ID.toString())));
        }
    }

    // =========================================================================
    // Business rule violation — 422 Unprocessable Entity
    // =========================================================================

    @Nested
    @DisplayName("422 Unprocessable Entity — invalid state transition")
    class BusinessRuleViolations {

        @Test
        @DisplayName("user already holds the role → 422")
        void should_return_422_when_user_already_has_the_role() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "User already holds role CHANGE_LEAD."))
                    .when(handler).handle(any());

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.CHANGE_LEAD)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message",
                            containsString("CHANGE_LEAD")));
        }

        @Test
        @DisplayName("target user account is INACTIVE → 422")
        void should_return_422_when_user_is_inactive() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "Cannot assign a role to an INACTIVE user."))
                    .when(handler).handle(any());

            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(adminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.ADMIN)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message",
                            containsString("INACTIVE")));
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
            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.CHANGE_LEAD)))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("authenticated but non-ADMIN role → 403 Forbidden")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(post("/api/v1/users/{id}/roles", USER_ID)
                            .with(nonAdminJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validBody(UserRole.CHANGE_LEAD)))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
