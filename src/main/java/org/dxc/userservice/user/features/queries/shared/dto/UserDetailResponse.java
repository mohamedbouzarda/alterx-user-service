package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Full user response DTO. Returned by:
 *   GET /api/v1/users/{id}
 *
 * Contains all user fields including roles. Carries only the team's raw
 * {@code teamId} reference — no cross-service team lookup is performed here.
 * Used for detailed views (admin panel, user profile page).
 */
public record UserDetailResponse(
        UUID          id,
        String        externalAuthId,
        String        firstName,
        String        lastName,
        String        email,
        String        phone,
        LocalDate     birthday,
        UserStatus    status,
        Set<UserRole> roles,
        Instant       createdAt,
        UUID          teamId,
        String        imageUrl
) {}
