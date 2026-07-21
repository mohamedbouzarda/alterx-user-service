package org.dxc.userservice.user.features.queries.get_deleted_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.DeletedUserResponse;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.GetDeletedUsersQuery;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in.IGetDeletedUsersHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetDeletedUsersController {

    private final IGetDeletedUsersHandler handler;

    public GetDeletedUsersController(IGetDeletedUsersHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "List all soft-deleted users",
            description = "Returns users whose deletedAt is set. Never shown in normal user queries.")
    @ApiResponse(responseCode = "200", description = "List of deleted users")
    @GetMapping("/deleted")
    @RolesAllowed("ADMIN")
    public ResponseEntity<List<DeletedUserResponse>> getDeletedUsers() {
        return ResponseEntity.ok(handler.handle(new GetDeletedUsersQuery()));
    }
}
