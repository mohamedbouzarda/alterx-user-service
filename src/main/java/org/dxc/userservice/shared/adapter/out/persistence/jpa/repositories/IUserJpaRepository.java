package org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.querydsl.QuerydslPredicateExecutor;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for the {@code users} table.
 *
 * <p>Never used directly by application handlers. All access goes through:
 * <ul>
 *   <li>{@code UserWriteJpaRepositoryAdapter} — commands (save, findById for mutation)</li>
 *   <li>Feature-specific read adapters — queries (per-slice read model implementations)</li>
 * </ul>
 *
 * <p>{@link QuerydslPredicateExecutor} enables dynamic predicate-based filtering
 * via {@code UserPredicateBuilder} for the filter_users feature.
 */
public interface IUserJpaRepository
        extends JpaRepository<UserJpaEntity, UUID>,
        QuerydslPredicateExecutor<UserJpaEntity> {

    // ── Identity lookups — used by command handlers ───────────────────────────

    Optional<UserJpaEntity> findByEmail(String email);

    Optional<UserJpaEntity> findByExternalAuthId(String externalAuthId);

    boolean existsByEmail(String email);

    // ── Role-scoped pages — used by GetUsersByRole query slice ────────────────

    @Query("""
            SELECT DISTINCT u FROM UserJpaEntity u
            JOIN u.roles r
            WHERE r = :role
              AND u.status = :status
            """)
    Page<UserJpaEntity> findByRoleAndStatus(
            @Param("role") UserRole role,
            @Param("status") UserStatus status,
            Pageable pageable);

    @Query("""
            SELECT DISTINCT u FROM UserJpaEntity u
            JOIN u.roles r
            WHERE r = :role
            """)
    Page<UserJpaEntity> findByRole(
            @Param("role") UserRole role,
            Pageable pageable);

    // ── Summary projections — used by read adapters in query slices ───────────
    //
    // Returns only the columns needed for list views.
    // Avoids loading the full entity (with its EAGER roles) for paginated lists.

    @Query("""
            SELECT
                u.id              AS id,
                u.firstName       AS firstName,
                u.lastName        AS lastName,
                u.email           AS email,
                u.phone           AS phone,
                u.status          AS status,
                u.domainCreatedAt AS createdAt
            FROM UserJpaEntity u
            WHERE u.id IN :ids
            """)
    List<IUserSummaryProjection> findSummariesByIds(@Param("ids") List<UUID> ids);
}