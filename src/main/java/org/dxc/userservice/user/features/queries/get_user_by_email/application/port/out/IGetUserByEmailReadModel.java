package org.dxc.userservice.user.features.queries.get_user_by_email.application.port.out;

import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

import java.util.Optional;

public interface IGetUserByEmailReadModel {
    Optional<UserDetailResponse> findByEmail(String email);
}
