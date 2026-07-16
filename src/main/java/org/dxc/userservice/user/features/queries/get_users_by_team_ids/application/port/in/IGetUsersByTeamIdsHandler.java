package org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.GetUsersByTeamIdsQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

public interface IGetUsersByTeamIdsHandler
        extends IQueryHandler<PageResult<UserSummaryResponse>, GetUsersByTeamIdsQuery> {
    PageResult<UserSummaryResponse> handle(GetUsersByTeamIdsQuery query);
}
