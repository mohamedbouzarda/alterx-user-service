package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.query.pagination.PageQuery;

import java.util.UUID;

/**
 * Query carrying filter and pagination parameters for FilterUsers.
 *
 * @param filter             the filter criteria (all fields optional)
 * @param pageQuery          pagination and sort parameters
 * @param callerIsChangeLead {@code true} when the authenticated caller holds
 *                           CHANGE_LEAD but not ADMIN — {@code FilterUsersHandler}
 *                           then restricts {@code filter} server-side to
 *                           TEAM_LEADs in the caller's own campus, regardless
 *                           of what the client requested. Set by {@code FilterUsersController}.
 * @param callerTeamId       the caller's own team, used to resolve their campus
 *                           when {@code callerIsChangeLead} is {@code true};
 *                           {@code null} if the caller has no team (yields zero
 *                           results rather than an error — see {@code FilterUsersHandler}).
 */
public record FilterUsersQuery(
        UserFilter filter,
        PageQuery  pageQuery,
        boolean    callerIsChangeLead,
        UUID       callerTeamId
) {}