package org.dxc.userservice.user.features.commands.deactivate_user.application;

import java.util.UUID;

/**
 * Command for the DeactivateUser use case.
 *
 * @param userId      the internal UUID of the user to deactivate
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record DeactivateUserCommand(UUID userId, UUID requesterId) {}