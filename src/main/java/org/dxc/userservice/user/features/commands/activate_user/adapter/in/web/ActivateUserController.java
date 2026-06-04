package org.dxc.userservice.user.features.commands.activate_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.activate_user.application.ActivateUserCommand;
import org.dxc.userservice.user.features.commands.activate_user.application.port.in.IActivateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the ActivateUser use case.
 * PATCH /api/v1/users/{id}/activate — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class ActivateUserController {

    private final IActivateUserHandler handler;

    public ActivateUserController(IActivateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Activate a user account",
            description = "Transitions the user status from INACTIVE to ACTIVE " +
                    "and re-enables the account in the identity provider.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User activated successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is already ACTIVE"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PatchMapping("/{id}/activate")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> activateUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new ActivateUserCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}