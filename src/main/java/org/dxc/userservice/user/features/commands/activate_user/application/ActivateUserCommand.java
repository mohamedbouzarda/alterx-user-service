package org.dxc.userservice.user.features.commands.activate_user.application;

import java.util.UUID;

/**
 * @param userId the internal UUID of the user to activate
 */
public record ActivateUserCommand(UUID userId) {}
