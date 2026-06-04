package org.dxc.userservice.user.features.commands.reset_password.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.reset_password.application.ResetPasswordCommand;
import org.dxc.userservice.user.features.commands.reset_password.application.port.in.IResetPasswordHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the ResetPassword use case.
 * POST /api/v1/users/{id}/reset-password — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class ResetPasswordController {

    private final IResetPasswordHandler handler;

    public ResetPasswordController(IResetPasswordHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Reset a user's password",
            description = "Generates a new temporary password and sets it in the identity provider. " +
                    "The user must change it on next login. Only works on ACTIVE accounts.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password reset successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is INACTIVE — cannot reset password"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/{id}/reset-password")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> resetPassword(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new ResetPasswordCommand(id, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}