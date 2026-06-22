package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.util.UUID;

/**
 * Filter parameters for the FilterUsers use case.
 * All fields are optional — null means "no filter on this field".
 *
 * <p>Pure application record — no framework dependency.
 * Translated to a QueryDSL predicate by {@code UserPredicateBuilder}
 * in the infrastructure adapter.
 */
public record UserFilter(
        String     firstName,
        String     lastName,
        String     email,
        UserStatus status,
        UserRole   role,
        UUID       teamId
) {
    public static UserFilter empty() {
        return new UserFilter(null, null, null, null, null, null);
    }
}