package org.dxc.userservice.user.features.queries.get_user_access_context.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.in.IGetUserAccessContextHandler;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.out.IGetUserAccessContextReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;

import java.util.Optional;
import java.util.UUID;

public class GetUserAccessContextHandler implements IGetUserAccessContextHandler {

    private final IGetUserAccessContextReadModel readModel;
    private final ITeamService teamService;

    public GetUserAccessContextHandler(IGetUserAccessContextReadModel readModel, ITeamService teamService) {
        this.readModel = readModel;
        this.teamService = teamService;
    }

    @Override
    public Optional<UserAccessContextResponse> handle(GetUserAccessContextQuery query) {
        return readModel.findById(query.userId())
                .map(context -> new UserAccessContextResponse(
                        context.id(), context.active(), context.roles(), resolveCampusId(query.userId()), context.authId()));
    }

    /**
     * Best-effort — a user without a team, or a team that cannot be resolved (deleted, or
     * org-service unavailable), has no known campus. Callers must fail closed on {@code null}.
     */
    private UUID resolveCampusId(UUID userId) {
        return readModel.findTeamIdById(userId)
                .flatMap(teamId -> teamService.getTeamHierarchy(teamId.toString()))
                .map(TeamHierarchyResponse::campusId)
                .orElse(null);
    }
}
