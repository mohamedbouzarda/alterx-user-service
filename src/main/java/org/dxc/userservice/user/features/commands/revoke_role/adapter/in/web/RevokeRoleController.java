package org.dxc.userservice.user.features.commands.revoke_role.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.commands.revoke_role.application.RevokeRoleCommand;
import org.dxc.userservice.user.features.commands.revoke_role.application.port.in.IRevokeRoleHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the RevokeRole use case.
 * DELETE /api/v1/users/{id}/roles/{role} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class RevokeRoleController {

    private final IRevokeRoleHandler handler;

    public RevokeRoleController(IRevokeRoleHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Revoke a role from a user",
            description = "Revokes a realm role from the user in the system and the identity provider. " +
                    "The role will be absent from JWT tokens issued after this call.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Role revoked successfully"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User does not hold this role"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @DeleteMapping("/{id}/roles/{role}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> revokeRole(
            @PathVariable UUID id,
            @PathVariable UserRole role,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new RevokeRoleCommand(id, role, UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}