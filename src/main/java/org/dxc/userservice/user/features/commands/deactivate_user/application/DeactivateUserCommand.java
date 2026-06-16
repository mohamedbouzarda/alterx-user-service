package org.dxc.userservice.user.features.commands.deactivate_user.application;

import java.util.UUID;

/**
 * @param userId the internal UUID of the user to deactivate
 */
public record DeactivateUserCommand(UUID userId) {}
