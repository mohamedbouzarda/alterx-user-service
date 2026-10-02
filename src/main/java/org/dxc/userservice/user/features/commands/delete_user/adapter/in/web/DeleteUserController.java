package org.dxc.userservice.user.features.commands.delete_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.delete_user.application.DeleteUserCommand;
import org.dxc.userservice.user.features.commands.delete_user.application.port.in.IDeleteUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the DeleteUser use case.
 * DELETE /api/v1/users/{id} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class DeleteUserController {

    private final IDeleteUserHandler handler;
    private final IUserRepository    userRepository;

    public DeleteUserController(IDeleteUserHandler handler, IUserRepository userRepository) {
        this.handler = handler;
        this.userRepository = userRepository;
    }

    @Operation(summary = "Delete a user",
            description = "Soft-deletes the user in the DB (status → DELETED) and permanently " +
                    "removes the account from the identity provider. The data is retained " +
                    "for audit trail. An admin can never delete their own account.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Cannot delete your own account"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "422", description = "User is already DELETED"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @DeleteMapping("/{id}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        UUID callerId = userRepository.findByExternalAuthId(jwt.getSubject()).map(User::getId).orElse(null);
        handler.handle(new DeleteUserCommand(id, callerId));
        return ResponseEntity.noContent().build();
    }
}
