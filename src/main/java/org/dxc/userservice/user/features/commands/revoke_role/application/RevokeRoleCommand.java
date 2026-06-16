package org.dxc.userservice.user.features.commands.revoke_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * @param userId the internal UUID of the target user
 * @param role   the role to revoke
 */
public record RevokeRoleCommand(UUID userId, UserRole role) {}
