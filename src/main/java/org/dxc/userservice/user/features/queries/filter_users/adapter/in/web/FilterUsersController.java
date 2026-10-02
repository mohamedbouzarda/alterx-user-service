package org.dxc.userservice.user.features.queries.filter_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResponse;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.shared.query.pagination.SortQuery;
import org.dxc.userservice.shared.query.pagination.UserSortField;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.TeamId;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the FilterUsers use case.
 * GET /api/v1/users — restricted to ADMIN and CHANGE_LEAD roles. A CHANGE_LEAD's
 * results are further scoped server-side (see {@code FilterUsersHandler}) to
 * TEAM_LEADs in their own campus, regardless of the roles/teamId params they pass.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class FilterUsersController {

    private final IFilterUsersHandler handler;
    private final IUserRepository     userRepository;

    public FilterUsersController(IFilterUsersHandler handler, IUserRepository userRepository) {
        this.handler = handler;
        this.userRepository = userRepository;
    }

    @Operation(summary = "Filter users",
            description = "Returns a paginated list of users matching the given filters. " +
                    "All filter parameters are optional.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of users returned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN or CHANGE_LEAD role required")
    })
    @GetMapping
    @RolesAllowed({"ADMIN", "CHANGE_LEAD"})
    public ResponseEntity<PageResponse<UserSummaryResponse>> filterUsers(
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) String email,
            @Parameter(description = "Filter by status. Deleted users are not accessible here — use GET /api/v1/users/deleted instead.",
                       schema = @Schema(allowableValues = {"ACTIVE", "INACTIVE"}))
            @RequestParam(required = false) UserStatus status,
            @Parameter(description = "Filter by role(s) — repeat the param for multiple roles (e.g. roles=ADMIN&roles=TEAM_LEAD). A user matching ANY of the given roles is included.")
            @RequestParam(required = false) Set<UserRole> roles,
            @RequestParam(required = false) UUID teamId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            @AuthenticationPrincipal Jwt jwt) {

        if (status == UserStatus.DELETED)
            throw new BadRequestException(
                    "Cannot filter by DELETED status — use GET /api/v1/users/deleted to list soft-deleted users.");

        String sortProperty = UserSortField.fromParam(sortBy).property();

        Optional<User> caller = userRepository.findByExternalAuthId(jwt.getSubject());

        // Never let an admin see (and therefore never let them select) their own row —
        // the first line of defense against self-deletion. See also the backend
        // safety nets in DeleteUserHandler / BulkDeleteUsersHandler.
        UUID callerId = caller.map(User::getId).orElse(null);

        // A CHANGE_LEAD (and not also ADMIN) only ever gets TEAM_LEADs from their
        // own campus — enforced server-side in FilterUsersHandler, not here, since
        // resolving "their own campus" requires the read model + ITeamService.
        boolean callerIsChangeLead = caller
                .map(user -> user.getRoles().contains(UserRole.CHANGE_LEAD) && !user.getRoles().contains(UserRole.ADMIN))
                .orElse(false);
        UUID callerTeamId = caller.map(User::getTeamId).map(TeamId::value).orElse(null);

        PageResult<UserSummaryResponse> result = handler.handle(new FilterUsersQuery(
                new UserFilter(firstName, lastName, email, status, roles, teamId, callerId, null),
                PageQuery.of(page, size, SortQuery.of(sortProperty, sortDir)),
                callerIsChangeLead,
                callerTeamId
        ));

        return ResponseEntity.ok(PageResponse.from(result));
    }
}