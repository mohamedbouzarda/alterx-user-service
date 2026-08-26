package org.dxc.userservice.user.features.queries.get_users_by_role.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.seedwork.query.pagination.PageResponse;
import org.dxc.userservice.seedwork.query.pagination.PageResult;
import org.dxc.userservice.seedwork.query.pagination.SortQuery;
import org.dxc.userservice.seedwork.query.pagination.UserSortField;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.GetUsersByRoleQuery;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in.IGetUsersByRoleHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the GetUsersByRole use case.
 * GET /api/v1/users/by-role/{role} — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetUsersByRoleController {

    private final IGetUsersByRoleHandler handler;

    public GetUsersByRoleController(IGetUsersByRoleHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get users by role",
            description = "Returns a paginated list of users holding the given role. " +
                    "Optionally filter by status.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of users returned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping("/by-role/{role}")
    @RolesAllowed("ADMIN")
    public ResponseEntity<PageResponse<UserSummaryResponse>> getUsersByRole(
            @PathVariable UserRole role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        String sortProperty = UserSortField.fromParam(sortBy).property();

        PageResult<UserSummaryResponse> result = handler.handle(new GetUsersByRoleQuery(
                role,
                status,
                PageQuery.of(page, size, SortQuery.of(sortProperty, sortDir))
        ));

        return ResponseEntity.ok(PageResponse.from(result));
    }
}