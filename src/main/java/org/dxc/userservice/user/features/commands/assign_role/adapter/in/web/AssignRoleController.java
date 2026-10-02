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

    @Operation(summary = "Assign one or more roles to a user",
            description = "Assigns one or more realm roles to the user in the system and the identity " +
                    "provider in a single request, instead of calling this endpoint once per role. " +
                    "All roles are applied atomically — if any one of them is rejected, none are " +
                    "assigned. The role(s) will appear in JWT tokens issued after this call.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Role(s) assigned successfully"),
            @ApiResponse(responseCode = "400", description = "Empty role list, or an invalid role value"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User already holds one of the roles, is INACTIVE, or the assignment would combine ADMIN with another role (ADMIN is exclusive)"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/{id}/roles")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID id,
            @Valid @RequestBody AssignRoleRequest request) {

        handler.handle(new AssignRoleCommand(id, request.roles()));
        return ResponseEntity.noContent().build();
    }
}