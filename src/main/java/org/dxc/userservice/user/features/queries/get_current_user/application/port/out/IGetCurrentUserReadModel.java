package org.dxc.userservice.user.features.queries.get_current_user.application.port.out;

import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

import java.util.Optional;

/**
 * Read port for resolving a local user from the identity-provider subject.
 */
public interface IGetCurrentUserReadModel {
    Optional<UserSummaryResponse> findByExternalAuthId(String externalAuthId);
}
