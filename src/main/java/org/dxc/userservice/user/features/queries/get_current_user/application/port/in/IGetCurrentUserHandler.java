package org.dxc.userservice.user.features.queries.get_current_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_current_user.application.GetCurrentUserQuery;
import org.dxc.userservice.user.features.queries.get_current_user.application.dto.CurrentUserResponse;

/**
 * Input port for retrieving the authenticated caller's profile summary.
 */
public interface IGetCurrentUserHandler
        extends IQueryHandler<CurrentUserResponse, GetCurrentUserQuery> {
}
