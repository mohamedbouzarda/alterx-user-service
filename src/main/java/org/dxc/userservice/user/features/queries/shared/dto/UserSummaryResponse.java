package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Lean user response DTO. Returned by paginated list endpoints:
 *   GET /api/v1/users (FilterUsers, supports ?role=... filtering)
 *   GET /api/v1/users/by-team-ids (GetUsersByTeamIds)
 *
 * <p>{@code roles} is populated for FilterUsers only — {@code FilterUsersJpaAdapter}
 * fetches it with a dedicated query scoped to the already-resolved page of IDs,
 * so pagination still avoids loading each user's full object graph. Other
 * consumers of this DTO (GetUsersByTeamIds) report an empty set for now; full
 * role detail for a single user remains available via GET /api/v1/users/{id}.
 */
public record UserSummaryResponse(
        UUID          id,
        String        externalAuthId,
        String        firstName,
        String        lastName,
        String        email,
        String        phone,
        UserStatus    status,
        Instant       createdAt,
        UUID          teamId,
        String        imageUrl,
        Set<UserRole> roles
) {}