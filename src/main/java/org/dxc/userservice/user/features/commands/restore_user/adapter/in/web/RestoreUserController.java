package org.dxc.userservice.user.features.commands.restore_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.commands.restore_user.application.RestoreUserCommand;
import org.dxc.userservice.user.features.commands.restore_user.application.port.in.IRestoreUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class RestoreUserController {

    private final IRestoreUserHandler handler;

    public RestoreUserController(IRestoreUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Restore a soft-deleted user",
            description = "Clears deletedAt, sets status back to ACTIVE, and re-enables the Keycloak account.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User restored successfully"),
            @ApiResponse(responseCode = "404", description = "Deleted user not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PutMapping("/{id}/restore")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> restoreUser(@PathVariable UUID id) {
        handler.handle(new RestoreUserCommand(id));
        return ResponseEntity.noContent().build();
    }
}
