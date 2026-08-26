package org.dxc.userservice.user.features.queries.get_user_hierarchy.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.in.IGetUserHierarchyHandler;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.out.IGetUserHierarchyReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserHierarchyResponse;

import java.util.UUID;

public class GetUserHierarchyHandler implements IGetUserHierarchyHandler {

    private final IGetUserHierarchyReadModel readModel;
    private final ITeamService               teamService;

    public GetUserHierarchyHandler(IGetUserHierarchyReadModel readModel, ITeamService teamService) {
        this.readModel   = readModel;
        this.teamService = teamService;
    }

    @Override
    public UserHierarchyResponse handle(GetUserHierarchyQuery query) {
        UUID teamId = readModel.findTeamIdByUserId(query.userId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User " + query.userId() + " has no team assigned"));

        TeamHierarchyResponse hierarchy = teamService.getTeamHierarchy(teamId.toString())
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));

        return new UserHierarchyResponse(query.userId(), hierarchy);
    }
}
