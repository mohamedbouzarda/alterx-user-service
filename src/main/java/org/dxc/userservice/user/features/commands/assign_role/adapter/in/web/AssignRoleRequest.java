package org.dxc.userservice.user.features.commands.assign_role.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import org.dxc.userservice.user.domain.enums.UserRole;

/**
 * HTTP request body for POST /api/v1/users/{id}/roles.
 */
public record AssignRoleRequest(
        @NotNull(message = "Role is required.")
        UserRole role
) {}