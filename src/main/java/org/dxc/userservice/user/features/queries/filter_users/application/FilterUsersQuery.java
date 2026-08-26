package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.seedwork.query.pagination.PageQuery;

/**
 * Query carrying filter and pagination parameters for FilterUsers.
 *
 * @param filter    the filter criteria (all fields optional)
 * @param pageQuery pagination and sort parameters
 */
public record FilterUsersQuery(
        UserFilter filter,
        PageQuery  pageQuery
) {}