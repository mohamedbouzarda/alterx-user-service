package org.dxc.userservice.user.features.commands.set_profile_picture.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.dxc.userservice.shared.adapter.in.web.utils.MultipartFileUtils;
import org.dxc.userservice.shared.adapter.in.web.validation.annotations.ValidImageFile;
import org.dxc.userservice.user.features.commands.set_profile_picture.application.SetProfilePictureCommand;
import org.dxc.userservice.user.features.commands.set_profile_picture.application.port.in.ISetProfilePictureHandler;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * REST controller for the SetProfilePicture use case.
 *
 * <p>Self-service: {@code PUT /api/v1/users/{userId}/profile-picture} — any
 * authenticated role, but the handler rejects (403) any caller who is not the
 * owner of {@code {userId}}. PUT semantics: uploading replaces the existing picture.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
@Validated
public class SetProfilePictureController {

    private final ISetProfilePictureHandler handler;

    public SetProfilePictureController(ISetProfilePictureHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Set (or replace) your own profile picture",
            description = "Stores the image in object storage and replaces any existing picture. " +
                    "Only the owner of {userId} may call this.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Profile picture set successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid image file"),
            @ApiResponse(responseCode = "403", description = "Forbidden — caller is not the owner of this account"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    @PutMapping(path = "/{userId}/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> setProfilePicture(
            @PathVariable UUID userId,
            @ValidImageFile @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new SetProfilePictureCommand(
                userId,
                jwt.getSubject(),
                file.getOriginalFilename(),
                MultipartFileUtils.getBytesOrThrow(file)
        ));

        return ResponseEntity.noContent().build();
    }
}
