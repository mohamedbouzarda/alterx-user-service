package org.dxc.userservice.user.features.queries.filter_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

/**
 * Input port for the FilterUsers use case.
 */
public interface IFilterUsersHandler
        extends IQueryHandler<PageResult<UserSummaryResponse>, FilterUsersQuery> {
}