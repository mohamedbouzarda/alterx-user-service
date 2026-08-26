package org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out;

import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;

/**
 * Output port — read model for the GetUsersByRole use case.
 * Returns a Spring Data {@link Page} so the handler can use
 * {@code PageResult.from(page, mapper)} directly.
 */
public interface IGetUsersByRoleReadModel {
    Page<IUserSummaryProjection> findByRole(UserRole role, UserStatus status, PageQuery pageQuery);
}