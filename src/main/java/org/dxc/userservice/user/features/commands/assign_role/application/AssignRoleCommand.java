package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.Set;
import java.util.UUID;

/**
 * @param userId the internal UUID of the target user
 * @param roles  the role(s) to assign — applied atomically in one transaction
 */
public record AssignRoleCommand(UUID userId, Set<UserRole> roles) {}
