package org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out;

import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

import java.util.Optional;
import java.util.UUID;

public interface IGetUserByIdReadModel {
    Optional<UserDetailResponse> findById(UUID id);
}
