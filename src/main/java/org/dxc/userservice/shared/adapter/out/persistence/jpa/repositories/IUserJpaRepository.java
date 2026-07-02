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
 * Never used directly by application handlers —
 * all access goes through write and read adapters.
 */
public interface IUserJpaRepository
        extends JpaRepository<UserJpaEntity, UUID>,
        QuerydslPredicateExecutor<UserJpaEntity> {

    Optional<UserJpaEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    // ── Read-side — role queries with projections ─────────────────────────────

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt,
                   u.teamId          AS teamId
            FROM UserJpaEntity u JOIN u.roles r
            WHERE r = :role
            """)
    Page<IUserSummaryProjection> findSummariesByRole(
            @Param("role") UserRole role,
            Pageable pageable);

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt,
                   u.teamId          AS teamId
            FROM UserJpaEntity u JOIN u.roles r
            WHERE r = :role AND u.status = :status
            """)
    Page<IUserSummaryProjection> findSummariesByRoleAndStatus(
            @Param("role")   UserRole role,
            @Param("status") UserStatus status,
            Pageable pageable);

    // ── Read-side — filter query with projections (used by FilterUsers) ───────

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt,
                   u.teamId          AS teamId
            FROM UserJpaEntity u
            """)
    Page<IUserSummaryProjection> findAllSummaries(Pageable pageable);

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt,
                   u.teamId          AS teamId
            FROM UserJpaEntity u
            WHERE u.id IN :ids
            """)
    List<IUserSummaryProjection> findSummariesByIds(@Param("ids") List<UUID> ids);

    @Query("SELECT u.teamId FROM UserJpaEntity u WHERE u.id = :userId")
    Optional<UUID> findTeamIdByUserId(@Param("userId") UUID userId);

    // ── Read-side — by team IDs (used by GetUsersByTeamIds) ──────────────────

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt,
                   u.teamId          AS teamId
            FROM UserJpaEntity u
            WHERE u.teamId IN :teamIds
            """)
    Page<IUserSummaryProjection> findSummariesByTeamIds(
            @Param("teamIds") List<UUID> teamIds,
            Pageable pageable);

    @Query("""
            SELECT u.id              AS id,
                   u.firstName       AS firstName,
                   u.lastName        AS lastName,
                   u.email           AS email,
                   u.phone           AS phone,
                   u.status          AS status,
                   u.domainCreatedAt AS createdAt,
                   u.teamId          AS teamId
            FROM UserJpaEntity u JOIN u.roles r
            WHERE u.teamId IN :teamIds
              AND r = :role
            """)
    Page<IUserSummaryProjection> findSummariesByTeamIdsAndRole(
            @Param("teamIds") List<UUID> teamIds,
            @Param("role")    UserRole role,
            Pageable pageable);
}