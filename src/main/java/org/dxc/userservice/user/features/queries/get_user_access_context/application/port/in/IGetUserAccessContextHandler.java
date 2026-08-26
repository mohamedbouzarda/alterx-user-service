package org.dxc.userservice.user.features.queries.get_user_access_context.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.GetUserAccessContextQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;

import java.util.Optional;

/**
 * Input port for the GetUserAccessContext use case.
 */
public interface IGetUserAccessContextHandler
        extends IQueryHandler<Optional<UserAccessContextResponse>, GetUserAccessContextQuery> {
}
