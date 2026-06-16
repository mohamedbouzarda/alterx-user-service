package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * @param userId the internal UUID of the target user
 * @param role   the role to assign
 */
public record AssignRoleCommand(UUID userId, UserRole role) {}
