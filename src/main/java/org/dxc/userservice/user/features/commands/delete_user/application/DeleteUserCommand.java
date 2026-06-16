package org.dxc.userservice.user.features.commands.delete_user.application;

import java.util.UUID;

/**
 * @param userId the internal UUID of the user to delete
 */
public record DeleteUserCommand(UUID userId) {}
