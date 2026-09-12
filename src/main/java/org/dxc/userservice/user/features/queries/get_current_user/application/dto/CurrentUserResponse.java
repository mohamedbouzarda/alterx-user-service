package org.dxc.userservice.user.features.queries.get_current_user.application.dto;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Safe profile and authorization context for the authenticated caller.
 *
 * <p>This response is intentionally owned by the current-user query. It is
 * not a paginated user-list DTO: role data is needed by the authenticated
 * browser application to compose its navigation and role-specific screens.
 *
 * @param id local user identifier
 * @param firstName user's first name
 * @param lastName user's last name
 * @param email user's email address
 * @param phone user's phone number
 * @param status current account status
 * @param createdAt domain creation timestamp
 * @param teamId current team identifier, when assigned
 * @param roles AlterX roles carried by the validated access token
 * @param imageUrl short-lived presigned URL of the profile picture, or null if none
 */
public record CurrentUserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        UserStatus status,
        Instant createdAt,
        UUID teamId,
        List<UserRole> roles,
        String imageUrl
) {
    public CurrentUserResponse {
        roles = List.copyOf(roles);
    }
}
