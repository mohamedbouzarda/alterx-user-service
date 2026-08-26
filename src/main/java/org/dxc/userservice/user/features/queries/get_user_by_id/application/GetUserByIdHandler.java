package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamResponse;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out.IGetUserByIdReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

public class GetUserByIdHandler implements IGetUserByIdHandler {

    private final IGetUserByIdReadModel readModel;
    private final ITeamService          teamService;

    public GetUserByIdHandler(IGetUserByIdReadModel readModel, ITeamService teamService) {
        this.readModel   = readModel;
        this.teamService = teamService;
    }

    @Override
    public UserDetailResponse handle(GetUserByIdQuery query) {
        UserDetailResponse user = readModel.findById(query.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.userId()));

        TeamResponse team = null;
        if (user.teamId() != null) {
            team = teamService.findTeamById(user.teamId().toString()).orElse(null);
        }

        return new UserDetailResponse(
                user.id(),
                user.externalAuthId(),
                user.firstName(),
                user.lastName(),
                user.email(),
                user.phone(),
                user.birthday(),
                user.status(),
                user.roles(),
                user.createdAt(),
                user.teamId(),
                team
        );
    }
}
