package org.dxc.userservice.user.adapter.out.persistance.jpa.repositories;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.shared.projections.IUserRoleAssignmentProjection;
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

    // ── Read-side — filter query with projections (used by FilterUsers) ───────

    @Query("""
            SELECT u.id                 AS id,
                   u.externalAuthId     AS externalAuthId,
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
                   u.externalAuthId     AS externalAuthId,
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

    /**
     * Role assignments for a fixed set of users — one row per (user, role) pair.
     * Scoped to already-resolved IDs (e.g. a single page from FilterUsers) so
     * it never multiplies rows in a paginated query.
     */
    @Query("""
            SELECT u.id AS userId, r AS role
            FROM UserJpaEntity u JOIN u.roles r
            WHERE u.id IN :ids
            """)
    List<IUserRoleAssignmentProjection> findRoleAssignmentsByUserIds(@Param("ids") List<UUID> ids);

    /**
     * Distinct team IDs among users holding a given role — used by
     * {@code FilterUsersHandler} to resolve which teams a CHANGE_LEAD is
     * allowed to see (only those in their own campus). Soft-deleted users are
     * excluded automatically via {@code @SQLRestriction} on {@link UserJpaEntity},
     * which is the desired behavior here (unlike the deleted-users listing).
     */
    @Query("""
            SELECT DISTINCT u.teamId
            FROM UserJpaEntity u JOIN u.roles r
            WHERE r = :role AND u.teamId IS NOT NULL
            """)
    List<UUID> findDistinctTeamIdsByRole(@Param("role") UserRole role);

    // ── Soft-delete support — native queries bypass @SQLRestriction ───────────

    @Query(value = "SELECT * FROM users WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC",
           nativeQuery = true)
    List<UserJpaEntity> findAllDeleted();

    @Query(value = "SELECT * FROM users WHERE id = :id AND deleted_at IS NOT NULL",
           nativeQuery = true)
    Optional<UserJpaEntity> findDeletedById(@Param("id") UUID id);

    /**
     * Same (user, role) pairs as {@link #findRoleAssignmentsByUserIds}, but
     * native so it bypasses {@code @SQLRestriction("deleted_at IS NULL")} —
     * the JPQL version silently returns nothing for soft-deleted users since
     * Hibernate injects that restriction into every {@code UserJpaEntity}
     * query. Needed by {@code GetDeletedUsers} to show the roles a user held
     * before being deleted. Returns raw rows (not an interface projection)
     * because native-query row-to-projection binding does not reliably
     * convert the {@code role} varchar column to the {@link UserRole} enum.
     */
    @Query(value = "SELECT user_id, role FROM user_roles WHERE user_id IN :ids", nativeQuery = true)
    List<Object[]> findRoleAssignmentsByUserIdsIncludingDeleted(@Param("ids") List<UUID> ids);

    @Query(value = "SELECT COUNT(*) FROM users WHERE team_id = :teamId AND deleted_at IS NULL",
           nativeQuery = true)
    long countActiveByTeamId(@Param("teamId") UUID teamId);

    /**
     * Candidates for the nightly hard-delete purge — id + external auth id only,
     * so the scheduler can remove each Keycloak identity before purging the row.
     */
    @Query(value = """
            SELECT id AS id,
                   external_auth_id AS externalAuthId,
                   profile_picture_path AS profilePicturePath
            FROM users
            WHERE deleted_at IS NOT NULL
              AND deleted_at < NOW() - CAST(:days || ' days' AS INTERVAL)
            """, nativeQuery = true)
    List<org.dxc.userservice.user.features.scheduled.IUserPurgeCandidateProjection> findPurgeCandidatesOlderThan(@Param("days") int days);

    @Query(value = "DELETE FROM users WHERE id IN :ids", nativeQuery = true)
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    void deleteAllByIdIn(@Param("ids") List<UUID> ids);

    // ── Read-side — by team IDs (used by GetUsersByTeamIds) ──────────────────

    @Query("""
            SELECT u.id                 AS id,
                   u.externalAuthId     AS externalAuthId,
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
                   u.externalAuthId     AS externalAuthId,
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
