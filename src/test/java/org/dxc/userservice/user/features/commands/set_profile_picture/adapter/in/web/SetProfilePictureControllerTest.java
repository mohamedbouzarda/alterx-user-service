package org.dxc.userservice.user.features.commands.set_profile_picture.adapter.in.web;

import org.dxc.userservice.shared.application.exceptions.ForbiddenAccessException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.AbstractControllerTest;
import org.dxc.userservice.user.features.commands.set_profile_picture.application.SetProfilePictureCommand;
import org.dxc.userservice.user.features.commands.set_profile_picture.application.port.in.ISetProfilePictureHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SetProfilePictureController.class)
@DisplayName("PUT /api/v1/users/{userId}/profile-picture")
class SetProfilePictureControllerTest extends AbstractControllerTest {

    @MockitoBean
    private ISetProfilePictureHandler handler;

    private static final UUID USER_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");

    private MockMultipartFile image() {
        return new MockMultipartFile("file", "avatar.png", "image/png",
                "content".getBytes(StandardCharsets.UTF_8));
    }

    @Nested
    @DisplayName("204 No Content")
    class Success {

        @Test
        @DisplayName("forwards the caller subject and returns 204")
        void should_return_204() throws Exception {
            doNothing().when(handler).handle(any());

            mockMvc.perform(multipart("/api/v1/users/{userId}/profile-picture", USER_ID)
                            .file(image())
                            .with(req -> { req.setMethod("PUT"); return req; })
                            .with(adminJwt()))
                    .andExpect(status().isNoContent());

            ArgumentCaptor<SetProfilePictureCommand> captor =
                    ArgumentCaptor.forClass(SetProfilePictureCommand.class);
            verify(handler).handle(captor.capture());
            assertThat(captor.getValue().userId()).isEqualTo(USER_ID);
            assertThat(captor.getValue().callerExternalAuthId()).isEqualTo(ADMIN_UUID.toString());
        }
    }

    @Nested
    @DisplayName("Errors")
    class Errors {

        @Test
        @DisplayName("disallowed extension → 400")
        void invalid_extension_400() throws Exception {
            MockMultipartFile bad = new MockMultipartFile("file", "malware.exe",
                    "application/octet-stream", "x".getBytes(StandardCharsets.UTF_8));

            mockMvc.perform(multipart("/api/v1/users/{userId}/profile-picture", USER_ID)
                            .file(bad)
                            .with(req -> { req.setMethod("PUT"); return req; })
                            .with(adminJwt()))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(handler);
        }

        @Test
        @DisplayName("handler throws ForbiddenAccessException → 403")
        void not_owner_403() throws Exception {
            doThrow(new ForbiddenAccessException("set profile picture", "User"))
                    .when(handler).handle(any());

            mockMvc.perform(multipart("/api/v1/users/{userId}/profile-picture", USER_ID)
                            .file(image())
                            .with(req -> { req.setMethod("PUT"); return req; })
                            .with(nonAdminJwt()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("handler throws ResourceNotFoundException → 404")
        void missing_user_404() throws Exception {
            doThrow(new ResourceNotFoundException("User", USER_ID))
                    .when(handler).handle(any());

            mockMvc.perform(multipart("/api/v1/users/{userId}/profile-picture", USER_ID)
                            .file(image())
                            .with(req -> { req.setMethod("PUT"); return req; })
                            .with(adminJwt()))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("no token → 401")
        void no_token_401() throws Exception {
            mockMvc.perform(multipart("/api/v1/users/{userId}/profile-picture", USER_ID)
                            .file(image())
                            .with(req -> { req.setMethod("PUT"); return req; }))
                    .andExpect(status().isUnauthorized());

            verifyNoInteractions(handler);
        }
    }
}
