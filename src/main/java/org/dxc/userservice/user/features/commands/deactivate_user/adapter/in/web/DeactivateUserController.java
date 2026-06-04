package org.dxc.userservice.user.features.commands.deactivate_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.deactivate_user.application.DeactivateUserCommand;
import org.dxc.userservice.user.features.commands.deactivate_user.application.port.in.IDeactivateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the DeactivateUser use case.
 * PATCH /api/v1/users/{id}/deactivate — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class DeactivateUserController {

    private final IDeactivateUserHandler handler;

    public DeactivateUserController(IDeactivateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Deactivate a user account",
            description = "Transitions the user status from ACTIVE to INACTIVE " +
                    "and disables the account in the identity provider. " +
                    "The user cannot authenticate until reactivated.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User deactivated successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is already INACTIVE"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PatchMapping("/{id}/deactivate")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> deactivateUser(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new DeactivateUserCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}