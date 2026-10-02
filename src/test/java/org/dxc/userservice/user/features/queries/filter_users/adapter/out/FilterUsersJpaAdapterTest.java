package org.dxc.userservice.user.features.queries.filter_users.adapter.out;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.shared.UserRolesAttacher;
import org.dxc.userservice.user.features.queries.shared.projections.IUserRoleAssignmentProjection;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Plain Mockito unit tests for {@link FilterUsersJpaAdapter} — no Spring
 * context, no database. Focused on the roles-attachment logic added on top
 * of the pre-existing summary-projection querying, since that's the only
 * non-trivial behavior this class owns.
 */
@DisplayName("FilterUsersJpaAdapter")
class FilterUsersJpaAdapterTest {

    private IUserJpaRepository     jpaRepository;
    private FilterUsersJpaAdapter  sut;

    private static final UUID USER_1 = UUID.randomUUID();
    private static final UUID USER_2 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        jpaRepository = mock(IUserJpaRepository.class);
        sut = new FilterUsersJpaAdapter(jpaRepository, new UserRolesAttacher(jpaRepository));
    }

    private IUserSummaryProjection summaryOf(UUID id) {
        IUserSummaryProjection projection = mock(IUserSummaryProjection.class);
        when(projection.getId()).thenReturn(id);
        when(projection.getFirstName()).thenReturn("Fatima");
        when(projection.getLastName()).thenReturn("Zahrae");
        when(projection.getEmail()).thenReturn(id + "@dxc.com");
        when(projection.getPhone()).thenReturn("+212600000000");
        when(projection.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(projection.getCreatedAt()).thenReturn(Instant.now());
        when(projection.getTeamId()).thenReturn(null);
        when(projection.getProfilePicturePath()).thenReturn(null);
        return projection;
    }

    private IUserRoleAssignmentProjection roleAssignment(UUID userId, UserRole role) {
        IUserRoleAssignmentProjection assignment = mock(IUserRoleAssignmentProjection.class);
        when(assignment.getUserId()).thenReturn(userId);
        when(assignment.getRole()).thenReturn(role);
        return assignment;
    }

    // =========================================================================
    // Fast path — no filter predicate (findAllSummaries)
    // =========================================================================

    @Nested
    @DisplayName("When no filter is applied")
    class WhenNoFilterIsApplied {

        @Test
        @DisplayName("should attach each user's roles fetched via findRoleAssignmentsByUserIds")
        void should_attach_roles_to_unfiltered_page() {
            Pageable pageable = PageRequest.of(0, 20);
            Page<IUserSummaryProjection> basePage =
                    new PageImpl<>(List.of(summaryOf(USER_1), summaryOf(USER_2)), pageable, 2);
            List<IUserRoleAssignmentProjection> assignments = List.of(
                    roleAssignment(USER_1, UserRole.ADMIN),
                    roleAssignment(USER_2, UserRole.TEAM_LEAD),
                    roleAssignment(USER_2, UserRole.CHANGE_LEAD));

            when(jpaRepository.findAllSummaries(any())).thenReturn(basePage);
            when(jpaRepository.findRoleAssignmentsByUserIds(anyList())).thenReturn(assignments);

            Page<IUserSummaryProjection> result = sut.filter(UserFilter.empty(), PageQuery.of(0, 20, null));

            assertThat(result.getContent()).hasSize(2);
            assertThat(byId(result, USER_1).getRoles()).containsExactly(UserRole.ADMIN);
            assertThat(byId(result, USER_2).getRoles())
                    .containsExactlyInAnyOrder(UserRole.TEAM_LEAD, UserRole.CHANGE_LEAD);
        }

        @Test
        @DisplayName("should default to an empty role set for a user with no role assignments")
        void should_default_to_empty_roles_when_user_has_none() {
            Pageable pageable = PageRequest.of(0, 20);
            Page<IUserSummaryProjection> basePage = new PageImpl<>(List.of(summaryOf(USER_1)), pageable, 1);
            when(jpaRepository.findAllSummaries(any())).thenReturn(basePage);
            when(jpaRepository.findRoleAssignmentsByUserIds(anyList())).thenReturn(List.of());

            Page<IUserSummaryProjection> result = sut.filter(UserFilter.empty(), PageQuery.of(0, 20, null));

            assertThat(result.getContent().get(0).getRoles()).isEmpty();
        }

        @Test
        @DisplayName("should never query roles when the page is empty")
        void should_not_query_roles_for_empty_page() {
            Pageable pageable = PageRequest.of(0, 20);
            when(jpaRepository.findAllSummaries(any())).thenReturn(Page.empty(pageable));

            Page<IUserSummaryProjection> result = sut.filter(UserFilter.empty(), PageQuery.of(0, 20, null));

            assertThat(result.getContent()).isEmpty();
            verify(jpaRepository, never()).findRoleAssignmentsByUserIds(any());
        }
    }

    // =========================================================================
    // Filtered path — predicate non-null, ID re-ordering
    // =========================================================================

    @Nested
    @DisplayName("When a filter predicate is applied")
    class WhenFilterIsApplied {

        @Test
        @DisplayName("should attach roles to the re-ordered, filtered page")
        void should_attach_roles_to_filtered_page() {
            Pageable pageable = PageRequest.of(0, 20);
            UserJpaEntity entity = mock(UserJpaEntity.class);
            when(entity.getId()).thenReturn(USER_1);
            Page<UserJpaEntity> entityPage = new PageImpl<>(List.of(entity), pageable, 1);
            List<IUserSummaryProjection> summaries = List.of(summaryOf(USER_1));
            List<IUserRoleAssignmentProjection> assignments = List.of(roleAssignment(USER_1, UserRole.INCIDENT_MANAGER));

            when(jpaRepository.findAll(any(com.querydsl.core.types.Predicate.class), eq(pageable)))
                    .thenReturn(entityPage);
            when(jpaRepository.findSummariesByIds(List.of(USER_1))).thenReturn(summaries);
            when(jpaRepository.findRoleAssignmentsByUserIds(List.of(USER_1))).thenReturn(assignments);

            UserFilter filter = new UserFilter(null, null, null, UserStatus.ACTIVE, null, null, null, null);
            Page<IUserSummaryProjection> result = sut.filter(filter, PageQuery.of(0, 20, null));

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getRoles()).containsExactly(UserRole.INCIDENT_MANAGER);
        }
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private IUserSummaryProjection byId(Page<IUserSummaryProjection> page, UUID id) {
        return page.getContent().stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }
}
