package org.dxc.userservice.user.features.queries.get_users_by_team_ids.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.seedwork.query.pagination.PageResponse;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.GetUsersByTeamIdsQuery;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.in.IGetUsersByTeamIdsHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Internal endpoint — called only by other microservices (currently org-service),
 * never by an end-user client. Authorization is a realm role
 * ({@code USER_SERVICE_INTERNAL_CALLER}) granted to the calling service's
 * service-account, using the same role-based mechanism as user-facing
 * endpoints — not an OAuth scope, which carries no authorization meaning in
 * this system (see ARCHITECTURE_REVIEW_FINAL.md).
 */
@Tag(name = "Users (internal)", description = "Service-to-service user queries")
@RestController
@RequestMapping("/api/v1/users")
public class GetUsersByTeamIdsController {

    private final IGetUsersByTeamIdsHandler handler;

    public GetUsersByTeamIdsController(IGetUsersByTeamIdsHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get users by team IDs",
            description = "Returns a paginated list of users belonging to any of the given teams. " +
                    "Internal endpoint — called by org-service using a client_credentials token " +
                    "whose service-account holds the 'USER_SERVICE_INTERNAL_CALLER' realm role. " +
                    "Optionally filtered by role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of users returned"),
            @ApiResponse(responseCode = "403", description = "Forbidden — 'USER_SERVICE_INTERNAL_CALLER' role required")
    })
    @GetMapping("/by-team-ids")
    @PreAuthorize("hasRole('USER_SERVICE_INTERNAL_CALLER')")
    public ResponseEntity<PageResponse<UserSummaryResponse>> getByTeamIds(
            @RequestParam List<UUID> teamIds,
            @RequestParam(required = false) UserRole role,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(PageResponse.from(
                handler.handle(new GetUsersByTeamIdsQuery(
                        teamIds, role, PageQuery.of(page, size, null)))
        ));
    }
}
