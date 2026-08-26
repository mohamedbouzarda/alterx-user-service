package org.dxc.userservice.user.features.commands.activate_user.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.activate_user.application.port.in.IActivateUserHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MockMvc slice tests for {@link ActivateUserController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>204 — happy path, handler runs without error</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>422 — handler throws {@link InvalidEntityStateTransitionException}
 *             (user is already ACTIVE)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(ActivateUserController.class)
@DisplayName("PATCH /api/v1/users/{id}/activate")
class ActivateUserControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IActivateUserHandler handler;

    // ── Fixture ───────────────────────────────────────────────────────────────

    private static final UUID USER_ID =
            UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");

    // =========================================================================
    // Happy path — 204 No Content
    // =========================================================================

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("activates user, returns 204 with no body")
        void should_return_204_when_activation_succeeds() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(patch("/api/v1/users/{id}/activate", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNoContent());

            verify(handler).handle(any());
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

            mockMvc.perform(patch("/api/v1/users/{id}/activate", USER_ID)
                            .with(adminJwt()))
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
    class InvalidStateTransition {

        @Test
        @DisplayName("activating an already-ACTIVE user → 422")
        void should_return_422_when_user_is_already_active() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "Cannot activate a user that is already ACTIVE."))
                    .when(handler).handle(any());

            mockMvc.perform(patch("/api/v1/users/{id}/activate", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message",
                            containsString("already ACTIVE")));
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
            mockMvc.perform(patch("/api/v1/users/{id}/activate", USER_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("authenticated but non-ADMIN role → 403 Forbidden")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(patch("/api/v1/users/{id}/activate", USER_ID)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
