package org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.out;

import java.util.Optional;
import java.util.UUID;

public interface IGetUserHierarchyReadModel {
    /**
     * Returns the teamId for the given user.
     * Throws ResourceNotFoundException if the user does not exist.
     * Returns Optional.empty() if the user exists but has no team assigned.
     */
    Optional<UUID> findTeamIdByUserId(UUID userId);
}
