package org.dxc.userservice.user.features.queries.get_user_hierarchy.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.GetUserHierarchyQuery;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.in.IGetUserHierarchyHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserHierarchyResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetUserHierarchyController {

    private final IGetUserHierarchyHandler handler;

    public GetUserHierarchyController(IGetUserHierarchyHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user's organizational hierarchy",
            description = "Returns the full org chain for the user's team: team → department → campus → company → city → country.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Hierarchy found"),
            @ApiResponse(responseCode = "404", description = "User not found or user has no team assigned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/{id}/hierarchy")
    @RolesAllowed("ADMIN")
    public ResponseEntity<UserHierarchyResponse> getHierarchy(@PathVariable UUID id) {
        return ResponseEntity.ok(handler.handle(new GetUserHierarchyQuery(id)));
    }
}
