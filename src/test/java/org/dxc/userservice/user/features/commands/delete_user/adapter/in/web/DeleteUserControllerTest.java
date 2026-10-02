package org.dxc.userservice.user.features.commands.delete_user.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.delete_user.application.port.in.IDeleteUserHandler;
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
 * MockMvc slice tests for {@link DeleteUserController}.
 *
 * <p>Covered scenarios:
 * <ul>
 *   <li>204 — happy path (soft delete)</li>
 *   <li>404 — handler throws {@link ResourceNotFoundException}</li>
 *   <li>422 — handler throws {@link InvalidEntityStateTransitionException}
 *             (user is already DELETED)</li>
 *   <li>401 — no Bearer token</li>
 *   <li>403 — authenticated user lacks the ADMIN role</li>
 * </ul>
 */
@WebMvcTest(DeleteUserController.class)
@DisplayName("DELETE /api/v1/users/{id}")
class DeleteUserControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IDeleteUserHandler handler;

    @MockitoBean
    private IUserRepository userRepository;

    private static final UUID USER_ID =
            UUID.fromString("55555555-5555-5555-5555-555555555555");

    // =========================================================================
    // Happy path — 204 No Content
    // =========================================================================

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("soft-deletes user, returns 204 with no body")
        void should_return_204_when_delete_succeeds() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(delete("/api/v1/users/{id}", USER_ID)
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

            mockMvc.perform(delete("/api/v1/users/{id}", USER_ID)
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
    @DisplayName("422 Unprocessable Entity — already deleted")
    class BusinessRuleViolation {

        @Test
        @DisplayName("user is already DELETED → 422")
        void should_return_422_when_user_is_already_deleted() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "Cannot delete a user that is already DELETED."))
                    .when(handler).handle(any());

            mockMvc.perform(delete("/api/v1/users/{id}", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message", containsString("already DELETED")));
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
            mockMvc.perform(delete("/api/v1/users/{id}", USER_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(delete("/api/v1/users/{id}", USER_ID)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
