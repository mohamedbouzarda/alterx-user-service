package org.dxc.userservice.user.features.queries.get_user_by_id.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.GetUserByIdQuery;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the GetUserById use case.
 * GET /api/v1/users/{authId} — looks the target user up by their identity-provider
 * subject (Keycloak external auth ID), not the internal database UUID. Open to
 * any authenticated user — no role restriction.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetUserByIdController {

    private final IGetUserByIdHandler handler;

    public GetUserByIdController(IGetUserByIdHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user by their identity-provider (Auth) ID",
            description = "Returns the full user profile including roles. Looked up by the "
                        + "target's Keycloak external auth ID, not the internal database UUID. "
                        + "Accessible to any authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token")
    })
    @GetMapping("/{authId}")
    public ResponseEntity<UserDetailResponse> getUserById(@PathVariable String authId) {
        return ResponseEntity.ok(handler.handle(new GetUserByIdQuery(authId)));
    }
}