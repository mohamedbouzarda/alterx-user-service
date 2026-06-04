package org.dxc.userservice.user.features.commands.activate_user.application;

import java.util.UUID;

/**
 * Command for the ActivateUser use case.
 *
 * @param userId      the internal UUID of the user to activate
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record ActivateUserCommand(UUID userId, UUID requesterId) {}