package org.dxc.userservice.user.features.queries.get_users_by_role.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamResponse;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in.IGetUsersByRoleHandler;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public class GetUsersByRoleHandler implements IGetUsersByRoleHandler {

    private final IGetUsersByRoleReadModel readModel;
    private final UserDomainToDto          mapper;
    private final ITeamService             teamService;

    public GetUsersByRoleHandler(IGetUsersByRoleReadModel readModel,
                                 UserDomainToDto mapper,
                                 ITeamService teamService) {
        this.readModel   = readModel;
        this.mapper      = mapper;
        this.teamService = teamService;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(GetUsersByRoleQuery query) {
        PageResult<UserSummaryResponse> page = PageResult.from(
                readModel.findByRole(query.role(), query.status(), query.pageQuery()),
                mapper::toSummaryResponse
        );
        return enrich(page);
    }

    private PageResult<UserSummaryResponse> enrich(PageResult<UserSummaryResponse> page) {
        List<String> ids = page.content().stream()
                .map(UserSummaryResponse::teamId)
                .filter(Objects::nonNull)
                .distinct()
                .map(UUID::toString)
                .toList();

        if (ids.isEmpty()) return page;

        Map<UUID, String> teamNames = teamService.findTeamsByIds(ids).stream()
                .collect(Collectors.toMap(TeamResponse::id, TeamResponse::name));

        List<UserSummaryResponse> enriched = page.content().stream()
                .map(u -> u.teamId() != null
                        ? new UserSummaryResponse(u.id(), u.firstName(), u.lastName(), u.email(),
                                u.phone(), u.status(), u.createdAt(), u.teamId(),
                                teamNames.get(u.teamId()))
                        : u)
                .toList();

        return new PageResult<>(enriched, page.page(), page.size(),
                page.totalElements(), page.totalPages());
    }
}
