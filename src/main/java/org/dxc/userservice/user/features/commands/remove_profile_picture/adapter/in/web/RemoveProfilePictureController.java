package org.dxc.userservice.user.features.commands.remove_profile_picture.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.dxc.userservice.user.features.commands.remove_profile_picture.application.RemoveProfilePictureCommand;
import org.dxc.userservice.user.features.commands.remove_profile_picture.application.port.in.IRemoveProfilePictureHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the RemoveProfilePicture use case.
 *
 * <p>Self-service: {@code DELETE /api/v1/users/{userId}/profile-picture} — any
 * authenticated role, but the handler rejects (403) any caller who is not the
 * owner of {@code {userId}}. Idempotent.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class RemoveProfilePictureController {

    private final IRemoveProfilePictureHandler handler;

    public RemoveProfilePictureController(IRemoveProfilePictureHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Remove your own profile picture",
            description = "Deletes the stored picture, if any. Idempotent. " +
                    "Only the owner of {userId} may call this.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Profile picture removed (or none was set)"),
            @ApiResponse(responseCode = "403", description = "Forbidden — caller is not the owner of this account"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    @DeleteMapping("/{userId}/profile-picture")
    public ResponseEntity<Void> removeProfilePicture(
            @PathVariable UUID userId,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new RemoveProfilePictureCommand(userId, jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }
}
