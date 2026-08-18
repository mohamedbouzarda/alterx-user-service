package org.dxc.userservice.user.features.queries.get_user_access_context.application.port.out;

import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;

import java.util.Optional;
import java.util.UUID;

public interface IGetUserAccessContextReadModel {
    Optional<UserAccessContextResponse> findById(UUID id);
}
