package org.dxc.userservice.user.features.commands.remove_profile_picture.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ForbiddenAccessException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.remove_profile_picture.application.port.in.IRemoveProfilePictureHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RemoveProfilePictureController.class)
@DisplayName("DELETE /api/v1/users/{userId}/profile-picture")
class RemoveProfilePictureControllerTest extends AbstractControllerTest {

    @MockitoBean
    private IRemoveProfilePictureHandler handler;

    private static final UUID USER_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");

    @Test
    @DisplayName("owner → 204")
    void owner_204() throws Exception {
        doNothing().when(handler).handle(any());

        mockMvc.perform(delete("/api/v1/users/{userId}/profile-picture", USER_ID).with(adminJwt()))
                .andExpect(status().isNoContent());

        verify(handler).handle(any());
    }

    @Test
    @DisplayName("handler throws ForbiddenAccessException → 403")
    void not_owner_403() throws Exception {
        doThrow(new ForbiddenAccessException("remove profile picture", "User"))
                .when(handler).handle(any());

        mockMvc.perform(delete("/api/v1/users/{userId}/profile-picture", USER_ID).with(nonAdminJwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("handler throws ResourceNotFoundException → 404")
    void missing_user_404() throws Exception {
        doThrow(new ResourceNotFoundException("User", USER_ID)).when(handler).handle(any());

        mockMvc.perform(delete("/api/v1/users/{userId}/profile-picture", USER_ID).with(adminJwt()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("no token → 401")
    void no_token_401() throws Exception {
        mockMvc.perform(delete("/api/v1/users/{userId}/profile-picture", USER_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(handler);
    }
}
