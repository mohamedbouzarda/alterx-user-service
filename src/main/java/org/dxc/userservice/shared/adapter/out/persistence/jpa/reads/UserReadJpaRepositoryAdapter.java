package org.dxc.userservice.shared.adapter.out.persistence.jpa.reads;

import com.querydsl.core.types.Predicate;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.predicates.UserPredicateBuilder;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.out.IGetUserByEmailReadModel;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out.IGetUserByIdReadModel;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Shared JPA read adapter — implements all user query read models.
 *
 * <p>Following Yassin's pattern: one adapter per bounded context that
 * implements multiple read model interfaces. Avoids creating a separate
 * adapter class per query slice.
 *
 * <p>Implements:
 * <ul>
 *   <li>{@link IGetUserByIdReadModel}    — single user by UUID</li>
 *   <li>{@link IGetUserByEmailReadModel} — single user by email</li>
 *   <li>{@link IGetUsersByRoleReadModel} — paginated users by role</li>
 *   <li>{@link IFilterUsersReadModel}    — dynamic filtering via QueryDSL</li>
 * </ul>
 */
@Repository
@Transactional(readOnly = true)
public class UserReadJpaRepositoryAdapter
        implements IGetUserByIdReadModel, IGetUserByEmailReadModel,
                   IGetUsersByRoleReadModel, IFilterUsersReadModel {

    private final IUserJpaRepository jpaRepository;

    public UserReadJpaRepositoryAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    // ── IGetUserByIdReadModel ─────────────────────────────────────────────────

    @Override
    public Optional<UserDetailResponse> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDetailResponse);
    }

    // ── IGetUserByEmailReadModel ──────────────────────────────────────────────

    @Override
    public Optional<UserDetailResponse> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(this::toDetailResponse);
    }

    // ── IGetUsersByRoleReadModel ───────────────────────────────────────────────

    @Override
    public Page<IUserSummaryProjection> findByRole(UserRole role,
                                                   UserStatus status,
                                                   PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);
        return status != null
                ? jpaRepository.findSummariesByRoleAndStatus(role, status, pageable)
                : jpaRepository.findSummariesByRole(role, pageable);
    }

    // ── IFilterUsersReadModel ─────────────────────────────────────────────────

    @Override
    public Page<IUserSummaryProjection> filter(UserFilter filter, PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);

        Predicate predicate = UserPredicateBuilder.builder()
                .firstName(filter.firstName())
                .lastName(filter.lastName())
                .email(filter.email())
                .status(filter.status())
                .role(filter.role())
                .build();

        if (predicate == null) {
            // No filters — return all users as summary projections
            List<UUID> ids = jpaRepository.findAll(pageable)
                    .map(e -> e.getId())
                    .toList();
            return jpaRepository.findSummariesByIds(ids, pageable);
        }

        // Two-phase query: first get matching IDs via QueryDSL predicate,
        // then fetch projections for those IDs — avoids N+1 on roles collection.
        List<UUID> matchingIds = jpaRepository.findAll(predicate, pageable)
                .map(e -> e.getId())
                .toList();

        return jpaRepository.findSummariesByIds(matchingIds, pageable);
    }

    // ── Shared helpers ────────────────────────────────────────────────────────

    private UserDetailResponse toDetailResponse(UserJpaEntity e) {
        return new UserDetailResponse(
                e.getId(),
                e.getExternalAuthId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getPhone(),
                e.getBirthday(),
                e.getStatus(),
                e.getRoles(),
                e.getDomainCreatedAt()
        );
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