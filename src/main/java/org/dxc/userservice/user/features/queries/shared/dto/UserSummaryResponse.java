package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Lean user response DTO. Returned by paginated list endpoints:
 *   GET /api/v1/users (FilterUsers, supports ?role=... filtering)
 *   GET /api/v1/users/by-team-ids (GetUsersByTeamIds)
 *
 * No roles collection — avoids loading the full object graph on lists.
 * Role information is available via GET /api/v1/users/{id} when needed.
 */
public record UserSummaryResponse(
        UUID       id,
        String     firstName,
        String     lastName,
        String     email,
        String     phone,
        UserStatus status,
        Instant    createdAt,
        UUID       teamId,
        String     imageUrl
) {}