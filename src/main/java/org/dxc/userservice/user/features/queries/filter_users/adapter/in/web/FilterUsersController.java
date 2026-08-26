package org.dxc.userservice.user.features.queries.filter_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.seedwork.query.pagination.PageResponse;
import org.dxc.userservice.seedwork.query.pagination.PageResult;
import org.dxc.userservice.seedwork.query.pagination.SortQuery;
import org.dxc.userservice.seedwork.query.pagination.UserSortField;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.util.UUID;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the FilterUsers use case.
 * GET /api/v1/users — restricted to ADMIN role.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class FilterUsersController {

    private final IFilterUsersHandler handler;

    public FilterUsersController(IFilterUsersHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Filter users",
            description = "Returns a paginated list of users matching the given filters. " +
                    "All filter parameters are optional.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of users returned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @GetMapping
    @RolesAllowed("ADMIN")
    public ResponseEntity<PageResponse<UserSummaryResponse>> filterUsers(
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) String email,
            @Parameter(description = "Filter by status. Deleted users are not accessible here — use GET /api/v1/users/deleted instead.",
                       schema = @Schema(allowableValues = {"ACTIVE", "INACTIVE"}))
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) UUID teamId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir) {

        if (status == UserStatus.DELETED)
            throw new BadRequestException(
                    "Cannot filter by DELETED status — use GET /api/v1/users/deleted to list soft-deleted users.");

        String sortProperty = UserSortField.fromParam(sortBy).property();

        PageResult<UserSummaryResponse> result = handler.handle(new FilterUsersQuery(
                new UserFilter(firstName, lastName, email, status, role, teamId),
                PageQuery.of(page, size, SortQuery.of(sortProperty, sortDir))
        ));

        return ResponseEntity.ok(PageResponse.from(result));
    }
}