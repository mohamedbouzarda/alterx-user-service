package org.dxc.userservice.user.features.commands.update_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.update_user.application.UpdateUserCommand;
import org.dxc.userservice.user.features.commands.update_user.application.port.in.IUpdateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the UpdateUser use case.
 *
 * <p>PATCH semantics — only provided fields are updated.
 * Null fields in the request body are ignored by the handler.
 * Restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class UpdateUserController {

    private final IUpdateUserHandler handler;

    public UpdateUserController(IUpdateUserHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Update a user's profile",
            description = "Updates mutable profile fields. All fields are optional — " +
                    "only provided fields are updated. Email is immutable.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PutMapping("/{id}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<Void> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UpdateUserCommand command = new UpdateUserCommand(
                id,
                UUID.fromString(jwt.getSubject()),
                request.firstName() != null ? FirstName.of(request.firstName()) : null,
                request.lastName() != null ? LastName.of(request.lastName()) : null,
                request.phone() != null ? PhoneNumber.of(request.phone()) : null,
                request.birthday() != null ? Birthday.of(request.birthday()) : null
        );

        handler.handle(command);

        return ResponseEntity.noContent().build();
    }
}