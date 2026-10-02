package org.dxc.userservice.user.features.queries.filter_users.application.port.out;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

/**
 * Output port — read model for the FilterUsers use case.
 * Implemented by {@code FilterUsersJpaAdapter}.
 */
public interface IFilterUsersReadModel {
    Page<IUserSummaryProjection> filter(UserFilter filter, PageQuery pageQuery);

    /**
     * Distinct team IDs among users holding {@code role} — used to resolve
     * which teams are eligible when a CHANGE_LEAD's results must be scoped
     * to their own campus.
     */
    List<UUID> findDistinctTeamIdsByRole(UserRole role);
}