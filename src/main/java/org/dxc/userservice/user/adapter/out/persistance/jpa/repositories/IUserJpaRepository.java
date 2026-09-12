package org.dxc.userservice.user.adapter.out.persistance.jpa.repositories;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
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

    Optional<UserJpaEntity> findByExternalAuthId(String externalAuthId);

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
            SELECT u.id                 AS id,
                   u.firstName          AS firstName,
                   u.lastName           AS lastName,
                   u.email              AS email,
                   u.phone              AS phone,
                   u.status             AS status,
                   u.domainCreatedAt    AS createdAt,
                   u.teamId             AS teamId,
                   u.profilePicturePath AS profilePicturePath
            FROM UserJpaEntity u
            """)
    Page<IUserSummaryProjection> findAllSummaries(Pageable pageable);

    @Query("""
            SELECT u.id                 AS id,
                   u.firstName          AS firstName,
                   u.lastName           AS lastName,
                   u.email              AS email,
                   u.phone              AS phone,
                   u.status             AS status,
                   u.domainCreatedAt    AS createdAt,
                   u.teamId             AS teamId,
                   u.profilePicturePath AS profilePicturePath
            FROM UserJpaEntity u
            WHERE u.id IN :ids
            """)
    List<IUserSummaryProjection> findSummariesByIds(@Param("ids") List<UUID> ids);

    @Query("SELECT u.teamId FROM UserJpaEntity u WHERE u.id = :userId")
    Optional<UUID> findTeamIdByUserId(@Param("userId") UUID userId);

    // ── Soft-delete support — native queries bypass @SQLRestriction ───────────

    @Query(value = "SELECT * FROM users WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC",
           nativeQuery = true)
    List<UserJpaEntity> findAllDeleted();

    @Query(value = "SELECT * FROM users WHERE id = :id AND deleted_at IS NOT NULL",
           nativeQuery = true)
    Optional<UserJpaEntity> findDeletedById(@Param("id") UUID id);

    @Query(value = "SELECT COUNT(*) FROM users WHERE team_id = :teamId AND deleted_at IS NULL",
           nativeQuery = true)
    long countActiveByTeamId(@Param("teamId") UUID teamId);

    @Query(value = """
            DELETE FROM users
            WHERE deleted_at IS NOT NULL
              AND deleted_at < NOW() - CAST(:days || ' days' AS INTERVAL)
            """, nativeQuery = true)
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    void hardDeleteOlderThan(@Param("days") int days);

    // ── Read-side — by team IDs (used by GetUsersByTeamIds) ──────────────────

    @Query("""
            SELECT u.id                 AS id,
                   u.firstName          AS firstName,
                   u.lastName           AS lastName,
                   u.email              AS email,
                   u.phone              AS phone,
                   u.status             AS status,
                   u.domainCreatedAt    AS createdAt,
                   u.teamId             AS teamId,
                   u.profilePicturePath AS profilePicturePath
            FROM UserJpaEntity u
            WHERE u.teamId IN :teamIds
            """)
    Page<IUserSummaryProjection> findSummariesByTeamIds(
            @Param("teamIds") List<UUID> teamIds,
            Pageable pageable);

    @Query("""
            SELECT u.id                 AS id,
                   u.firstName          AS firstName,
                   u.lastName           AS lastName,
                   u.email              AS email,
                   u.phone              AS phone,
                   u.status             AS status,
                   u.domainCreatedAt    AS createdAt,
                   u.teamId             AS teamId,
                   u.profilePicturePath AS profilePicturePath
            FROM UserJpaEntity u JOIN u.roles r
            WHERE u.teamId IN :teamIds
              AND r = :role
            """)
    Page<IUserSummaryProjection> findSummariesByTeamIdsAndRole(
            @Param("teamIds") List<UUID> teamIds,
            @Param("role")    UserRole role,
            Pageable pageable);
}
