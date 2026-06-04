package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * Command for the AssignRole use case.
 *
 * @param userId      the internal UUID of the target user
 * @param role        the role to assign
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record AssignRoleCommand(UUID userId, UserRole role, UUID requesterId) {}