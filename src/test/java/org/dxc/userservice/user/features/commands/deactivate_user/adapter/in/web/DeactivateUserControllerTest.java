package org.dxc.userservice.user.features.commands.deactivate_user.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.deactivate_user.application.port.in.IDeactivateUserHandler;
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
 * MockMvc slice tests for {@link DeactivateUserController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>204 — happy path</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>422 — handler throws {@link InvalidEntityStateTransitionException}
 *             (user is already INACTIVE)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(DeactivateUserController.class)
@DisplayName("PATCH /api/v1/users/{id}/deactivate")
class DeactivateUserControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IDeactivateUserHandler handler;

    private static final UUID USER_ID =
            UUID.fromString("22222222-2222-2222-2222-222222222222");

    // =========================================================================
    // Happy path — 204 No Content
    // =========================================================================

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("deactivates user, returns 204 with no body")
        void should_return_204_when_deactivation_succeeds() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(patch("/api/v1/users/{id}/deactivate", USER_ID)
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
        @DisplayName("handler throws ResourceNotFoundException → 404")
        void should_return_404_when_user_does_not_exist() throws Exception {
            doThrow(new ResourceNotFoundException("User", USER_ID))
                    .when(handler).handle(any());

            mockMvc.perform(patch("/api/v1/users/{id}/deactivate", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message", containsString(USER_ID.toString())));
        }
    }

    // =========================================================================
    // Business rule violation — 422 Unprocessable Entity
    // =========================================================================

    @Nested
    @DisplayName("422 Unprocessable Entity — invalid state transition")
    class InvalidStateTransition {

        @Test
        @DisplayName("deactivating an already-INACTIVE user → 422")
        void should_return_422_when_user_is_already_inactive() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "Cannot deactivate a user that is already INACTIVE."))
                    .when(handler).handle(any());

            mockMvc.perform(patch("/api/v1/users/{id}/deactivate", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message", containsString("already INACTIVE")));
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
            mockMvc.perform(patch("/api/v1/users/{id}/deactivate", USER_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(patch("/api/v1/users/{id}/deactivate", USER_ID)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
