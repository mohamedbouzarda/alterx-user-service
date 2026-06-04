package org.dxc.userservice.user.features.queries.get_user_by_email.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.constraints.Email;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.GetUserByEmailQuery;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in.IGetUserByEmailHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the GetUserByEmail use case.
 * GET /api/v1/users/by-email?email=... — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
@Validated
public class GetUserByEmailController {

    private final IGetUserByEmailHandler handler;

    public GetUserByEmailController(IGetUserByEmailHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user by email",
            description = "Returns the full user profile for the given email address.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "400", description = "Invalid email format"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/by-email")
    @RolesAllowed("ADMIN")
    public ResponseEntity<UserDetailResponse> getUserByEmail(
            @RequestParam @Email(message = "Invalid email format.") String email) {

        return ResponseEntity.ok(handler.handle(new GetUserByEmailQuery(email)));
    }
}