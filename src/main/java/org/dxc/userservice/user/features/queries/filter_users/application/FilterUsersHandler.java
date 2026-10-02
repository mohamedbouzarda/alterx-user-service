package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class FilterUsersHandler implements IFilterUsersHandler {

    private final IFilterUsersReadModel readModel;
    private final UserDomainToDto       mapper;
    private final ITeamService          teamService;

    public FilterUsersHandler(IFilterUsersReadModel readModel, UserDomainToDto mapper, ITeamService teamService) {
        this.readModel   = readModel;
        this.mapper      = mapper;
        this.teamService = teamService;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(FilterUsersQuery query) {
        UserFilter filter = query.callerIsChangeLead()
                ? restrictToCallerCampusTeamLeads(query.filter(), query.callerTeamId())
                : query.filter();

        return PageResult.from(
                readModel.filter(filter, query.pageQuery()),
                mapper::toSummaryResponse
        );
    }

    /**
     * A CHANGE_LEAD may only ever see TEAM_LEADs in their own campus — this
     * overrides {@code roles} and sets {@code teamIds} regardless of what the
     * client requested, so the restriction can't be bypassed via query params.
     *
     * <p>There is no "teams in campus X" lookup on {@link ITeamService} (only
     * the reverse, team → campus), so this resolves every distinct team a
     * TEAM_LEAD belongs to, then keeps only those in the caller's campus.
     */
    private UserFilter restrictToCallerCampusTeamLeads(UserFilter filter, UUID callerTeamId) {
        UUID callerCampusId = resolveCampusId(callerTeamId);
        Set<UUID> eligibleTeamIds = callerCampusId == null
                ? Set.of()
                : readModel.findDistinctTeamIdsByRole(UserRole.TEAM_LEAD).stream()
                        .filter(teamId -> callerCampusId.equals(resolveCampusId(teamId)))
                        .collect(Collectors.toSet());

        return new UserFilter(
                filter.firstName(), filter.lastName(), filter.email(), filter.status(),
                Set.of(UserRole.TEAM_LEAD), filter.teamId(), filter.excludeUserId(), eligibleTeamIds
        );
    }

    /** Best-effort — a team that can't be resolved (deleted, or org-service unavailable) contributes no match. */
    private UUID resolveCampusId(UUID teamId) {
        if (teamId == null)
            return null;
        return teamService.getTeamHierarchy(teamId.toString()).map(TeamHierarchyResponse::campusId).orElse(null);
    }
}
