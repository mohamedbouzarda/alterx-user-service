package org.dxc.userservice.user.features.commands.assign_role.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.user.features.commands.assign_role.application.AssignRoleCommand;
import org.dxc.userservice.user.features.commands.assign_role.application.port.in.IAssignRoleHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the AssignRole use case.
 * POST /api/v1/users/{id}/roles — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class AssignRoleController {

    private final IAssignRoleHandler handler;

    public AssignRoleController(IAssignRoleHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Assign a role to a user",
            description = "Assigns a realm role to the user in the system and the identity provider. " +
                    "The role will appear in JWT tokens issued after this call.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Role assigned successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid role value"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User already holds this role or is INACTIVE"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/{id}/roles")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID id,
            @Valid @RequestBody AssignRoleRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        handler.handle(new AssignRoleCommand(id, request.role(), UUID.fromString(jwt.getSubject())));
        return ResponseEntity.noContent().build();
    }
}