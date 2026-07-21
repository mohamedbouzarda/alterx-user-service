package org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.DeletedUserResponse;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.GetDeletedUsersQuery;

import java.util.List;

public interface IGetDeletedUsersHandler
        extends IQueryHandler<List<DeletedUserResponse>, GetDeletedUsersQuery> {
}

