package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import java.util.UUID;

/**
 * Query carrying the ID of the user to retrieve.
 *
 * @param userId the internal UUID of the target user
 */
public record GetUserByIdQuery(UUID userId) {}