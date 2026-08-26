package org.dxc.userservice.user.features.queries.get_current_user.application;

/**
 * Query carrying the authenticated Keycloak subject of the current user.
 *
 * @param externalAuthId Keycloak subject extracted by the web adapter
 */
public record GetCurrentUserQuery(String externalAuthId) {}
