package org.dxc.userservice.user.features.commands.assign_role.adapter.in.web;

import jakarta.validation.constraints.NotEmpty;
import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.Set;

/**
 * HTTP request body for POST /api/v1/users/{id}/roles.
 *
 * <p>Accepts one or more roles so a caller can grant several roles to a user
 * in a single request instead of calling this endpoint repeatedly. All roles
 * are applied atomically — if any one of them is rejected by the domain
 * (already held, ADMIN-exclusivity conflict, INACTIVE user), none are
 * persisted.
 */
public record AssignRoleRequest(
        @NotEmpty(message = "At least one role is required.")
        Set<UserRole> roles
) {}