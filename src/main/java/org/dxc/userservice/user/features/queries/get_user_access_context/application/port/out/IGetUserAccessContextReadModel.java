package org.dxc.userservice.user.features.queries.get_user_access_context.application.port.out;

import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;

import java.util.Optional;
import java.util.UUID;

public interface IGetUserAccessContextReadModel {
    Optional<UserAccessContextResponse> findById(UUID id);

    /** Team of the user, or empty when the user does not exist or has no team. */
    Optional<UUID> findTeamIdById(UUID id);
}
