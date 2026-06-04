package org.dxc.userservice.user.features.queries.get_users_by_role.adapter.out;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA adapter implementing {@link IGetUsersByRoleReadModel}.
 * Returns a Spring Data {@link Page} of projections.
 *
 * NOTE: This adapter will be merged into {@code UserReadJpaRepositoryAdapter}
 * once FilterUsers is implemented — following Yassin's pattern of one shared
 * read adapter implementing multiple read model interfaces.
 */
@Repository
@Transactional(readOnly = true)
public class GetUsersByRoleJpaAdapter implements IGetUsersByRoleReadModel {

    private final IUserJpaRepository jpaRepository;

    public GetUsersByRoleJpaAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Page<IUserSummaryProjection> findByRole(UserRole role,
                                                   UserStatus status,
                                                   PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);

        return status != null
                ? jpaRepository.findSummariesByRoleAndStatus(role, status, pageable)
                : jpaRepository.findSummariesByRole(role, pageable);
    }

    private Pageable toPageable(PageQuery pageQuery) {
        if (pageQuery.sort() == null)
            return PageRequest.of(pageQuery.page(), pageQuery.size());

        Sort sort = pageQuery.sort().isAscending()
                ? Sort.by(pageQuery.sort().field()).ascending()
                : Sort.by(pageQuery.sort().field()).descending();

        return PageRequest.of(pageQuery.page(), pageQuery.size(), sort);
    }
}