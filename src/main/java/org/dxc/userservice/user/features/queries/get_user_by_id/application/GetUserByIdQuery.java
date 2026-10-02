package org.dxc.userservice.user.features.queries.get_user_by_id.application;

/**
 * Query carrying the identity-provider subject of the user to retrieve.
 *
 * @param authId the identity-provider subject (Keycloak external auth ID) of the target user
 */
public record GetUserByIdQuery(String authId) {}