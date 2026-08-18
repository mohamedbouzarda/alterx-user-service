package org.dxc.userservice.user.features.queries.get_user_access_context.application;

import java.util.UUID;

/**
 * Query carrying the ID of the user whose access context is requested.
 *
 * @param userId the internal UUID of the target user
 */
public record GetUserAccessContextQuery(UUID userId) {}
