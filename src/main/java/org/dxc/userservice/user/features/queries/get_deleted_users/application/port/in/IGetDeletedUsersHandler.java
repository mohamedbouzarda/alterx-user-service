package org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in;

import org.dxc.userservice.user.features.queries.get_deleted_users.application.DeletedUserResponse;

import java.util.List;

public interface IGetDeletedUsersHandler {
    List<DeletedUserResponse> handle();
}

