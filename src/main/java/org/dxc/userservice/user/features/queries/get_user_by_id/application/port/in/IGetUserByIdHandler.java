package org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.GetUserByIdQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

/**
 * Input port for the GetUserById use case.
 */
public interface IGetUserByIdHandler
        extends IQueryHandler<UserDetailResponse, GetUserByIdQuery> {
}