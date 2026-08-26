package org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.seedwork.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.GetUsersByRoleQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

/**
 * Input port for the GetUsersByRole use case.
 */
public interface IGetUsersByRoleHandler
        extends IQueryHandler<PageResult<UserSummaryResponse>, GetUsersByRoleQuery> {
}