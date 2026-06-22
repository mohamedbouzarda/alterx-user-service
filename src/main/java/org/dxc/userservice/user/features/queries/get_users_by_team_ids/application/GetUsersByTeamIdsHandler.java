package org.dxc.userservice.user.features.queries.get_users_by_team_ids.application;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.in.IGetUsersByTeamIdsHandler;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.out.IGetUsersByTeamIdsReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GetUsersByTeamIdsHandler implements IGetUsersByTeamIdsHandler {

    private final IGetUsersByTeamIdsReadModel readModel;
    private final UserDomainToDto             mapper;

    public GetUsersByTeamIdsHandler(IGetUsersByTeamIdsReadModel readModel, UserDomainToDto mapper) {
        this.readModel = readModel;
        this.mapper    = mapper;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(GetUsersByTeamIdsQuery query) {
        if (query.teamIds() == null || query.teamIds().isEmpty())
            return new PageResult<>(List.of(), query.pageQuery().page(), query.pageQuery().size(), 0L, 0);

        return PageResult.from(
                readModel.findByTeamIds(query.teamIds(), query.role(), query.pageQuery()),
                mapper::toSummaryResponse
        );
    }
}
