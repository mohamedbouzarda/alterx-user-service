package org.dxc.userservice.user.features.commands.delete_user.application;

import java.util.UUID;

/**
 * Command for the DeleteUser use case.
 *
 * @param userId      the internal UUID of the user to delete
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record DeleteUserCommand(UUID userId, UUID requesterId) {}