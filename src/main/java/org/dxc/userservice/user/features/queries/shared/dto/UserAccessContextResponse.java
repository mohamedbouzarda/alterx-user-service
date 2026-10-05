package org.dxc.userservice.user.features.queries.shared.dto;

import java.util.Set;
import java.util.UUID;

/**
 * Minimal identity and authorization facts response DTO. Returned by:
 *   GET /users/{id}/access-context
 *
 * Consumed by change-service's assignment handlers to validate a team lead
 * before assignment: the account must be active, hold the TEAM_LEAD role and
 * belong to the same campus as the Change.
 *
 * <p>{@code campusId} is the campus of the user's team, resolved through
 * org-service (the owner of the team -> campus relationship). It is {@code null}
 * when the user has no team or the campus cannot be resolved; callers must treat
 * that as "campus unknown" and fail closed.
 *
 * <p>{@code authId} is the user's identity-provider subject, i.e. the {@code sub}
 * claim of their access tokens. It is the identifier by which other services
 * recognise this user when they act (for example, recording a review decision),
 * as opposed to {@code id}, which is this service's internal identifier.
 */
public record UserAccessContextResponse(UUID id, boolean active, Set<String> roles, UUID campusId, String authId) {

    /** Access context without a resolved campus or identity-provider subject. */
    public UserAccessContextResponse(UUID id, boolean active, Set<String> roles) {
        this(id, active, roles, null, null);
    }
}
