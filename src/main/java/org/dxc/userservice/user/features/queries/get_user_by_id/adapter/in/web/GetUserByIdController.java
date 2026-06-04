package org.dxc.userservice.user.features.queries.get_user_by_id.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.GetUserByIdQuery;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for the GetUserById use case.
 * GET /api/v1/users/{id} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetUserByIdController {

    private final IGetUserByIdHandler handler;

    public GetUserByIdController(IGetUserByIdHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user by ID",
            description = "Returns the full user profile including roles.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/{id}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<UserDetailResponse> getUserById(@PathVariable UUID id) {
        return ResponseEntity.ok(handler.handle(new GetUserByIdQuery(id)));
    }
}