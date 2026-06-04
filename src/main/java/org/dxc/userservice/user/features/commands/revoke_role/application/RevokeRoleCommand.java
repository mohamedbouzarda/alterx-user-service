package org.dxc.userservice.user.features.commands.revoke_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * Command for the RevokeRole use case.
 *
 * @param userId      the internal UUID of the target user
 * @param role        the role to revoke
 * @param requesterId the UUID of the Admin performing the action (from JWT)
 */
public record RevokeRoleCommand(UUID userId, UserRole role, UUID requesterId) {}