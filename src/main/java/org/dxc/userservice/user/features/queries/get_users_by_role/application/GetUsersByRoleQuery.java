package org.dxc.userservice.user.features.queries.get_users_by_role.application;

import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

/**
 * Query carrying filter and pagination parameters for GetUsersByRole.
 *
 * @param role      the role to filter by (required)
 * @param status    optional status filter — null means all statuses
 * @param pageQuery pagination and sort parameters
 */
public record GetUsersByRoleQuery(
        UserRole  role,
        UserStatus status,
        PageQuery pageQuery
) {}