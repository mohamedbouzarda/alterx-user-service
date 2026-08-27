package org.dxc.userservice.user.features.queries.get_current_user.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.Set;

/**
 * Query carrying the authenticated Keycloak subject of the current user.
 *
 * @param externalAuthId Keycloak subject extracted by the web adapter
 * @param roles AlterX roles extracted from the validated Keycloak token
 */
public record GetCurrentUserQuery(String externalAuthId, Set<UserRole> roles) {
    public GetCurrentUserQuery {
        roles = Set.copyOf(roles);
    }
}
