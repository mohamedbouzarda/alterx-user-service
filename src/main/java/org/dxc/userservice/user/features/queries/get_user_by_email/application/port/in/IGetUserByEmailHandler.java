package org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.GetUserByEmailQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

/**
 * Input port for the GetUserByEmail use case.
 */
public interface IGetUserByEmailHandler
        extends IQueryHandler<UserDetailResponse, GetUserByEmailQuery> {
}