package org.dxc.userservice.user.features.queries.filter_users.application.port.out;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;

/**
 * Output port — read model for the FilterUsers use case.
 * Implemented by {@code UserReadJpaRepositoryAdapter}.
 */
public interface IFilterUsersReadModel {
    Page<IUserSummaryProjection> filter(UserFilter filter, PageQuery pageQuery);
}