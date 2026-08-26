package org.dxc.userservice.user.features.commands.restore_user.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.restore_user.application.port.in.IRestoreUserHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RestoreUserController.class)
@DisplayName("PUT /api/v1/users/{id}/restore")
class RestoreUserControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IRestoreUserHandler handler;

    private static final UUID USER_ID =
            UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("restores user, returns 204 with no body")
        void should_return_204_when_restore_succeeds() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(put("/api/v1/users/{id}/restore", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNoContent());

            verify(handler).handle(any());
        }
    }

    @Nested
    @DisplayName("404 Not Found")
    class NotFound {

        @Test
        @DisplayName("handler throws ResourceNotFoundException → 404")
        void should_return_404_when_deleted_user_does_not_exist() throws Exception {
            doThrow(new ResourceNotFoundException("Deleted user", USER_ID))
                    .when(handler).handle(any());

            mockMvc.perform(put("/api/v1/users/{id}/restore", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message", containsString(USER_ID.toString())));
        }
    }

    @Nested
    @DisplayName("422 Unprocessable Entity — invalid state transition")
    class InvalidStateTransition {

        @Test
        @DisplayName("restoring a user that is not actually deleted → 422")
        void should_return_422_when_user_is_not_deleted() throws Exception {
            doThrow(new InvalidEntityStateTransitionException(
                    "Operation [restore] cannot be applied — user is not deleted."))
                    .when(handler).handle(any());

            mockMvc.perform(put("/api/v1/users/{id}/restore", USER_ID)
                            .with(adminJwt()))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.status").value(422))
                    .andExpect(jsonPath("$.message", containsString("not deleted")));
        }
    }

    @Nested
    @DisplayName("Security")
    class Security {

        @Test
        @DisplayName("no Bearer token → 401")
        void should_return_401_when_no_token() throws Exception {
            mockMvc.perform(put("/api/v1/users/{id}/restore", USER_ID))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("non-ADMIN role → 403")
        void should_return_403_when_role_is_not_admin() throws Exception {
            mockMvc.perform(put("/api/v1/users/{id}/restore", USER_ID)
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(handler);
        }
    }
}
