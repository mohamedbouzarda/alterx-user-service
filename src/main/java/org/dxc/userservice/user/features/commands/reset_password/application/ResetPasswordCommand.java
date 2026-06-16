package org.dxc.userservice.user.features.commands.reset_password.application;

import java.util.UUID;

/**
 * @param userId the internal UUID of the target user
 */
public record ResetPasswordCommand(UUID userId) {}
