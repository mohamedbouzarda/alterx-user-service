package org.dxc.userservice.user.features.queries.shared;

import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.shared.projections.IUserRoleAssignmentProjection;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("UserRolesAttacher")
class UserRolesAttacherTest {

    private IUserJpaRepository jpaRepository;
    private UserRolesAttacher  sut;

    private static final UUID USER_1 = UUID.randomUUID();
    private static final UUID USER_2 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        jpaRepository = mock(IUserJpaRepository.class);
        sut = new UserRolesAttacher(jpaRepository);
    }

    private IUserSummaryProjection summaryOf(UUID id) {
        IUserSummaryProjection projection = mock(IUserSummaryProjection.class);
        when(projection.getId()).thenReturn(id);
        return projection;
    }

    private IUserRoleAssignmentProjection roleAssignment(UUID userId, UserRole role) {
        IUserRoleAssignmentProjection assignment = mock(IUserRoleAssignmentProjection.class);
        when(assignment.getUserId()).thenReturn(userId);
        when(assignment.getRole()).thenReturn(role);
        return assignment;
    }

    @Test
    @DisplayName("should attach each user's roles fetched via findRoleAssignmentsByUserIds")
    void should_attach_roles_to_summaries() {
        List<IUserSummaryProjection> summaries = List.of(summaryOf(USER_1), summaryOf(USER_2));
        List<IUserRoleAssignmentProjection> assignments = List.of(
                roleAssignment(USER_1, UserRole.ADMIN),
                roleAssignment(USER_2, UserRole.TEAM_LEAD),
                roleAssignment(USER_2, UserRole.CHANGE_LEAD));
        when(jpaRepository.findRoleAssignmentsByUserIds(anyList())).thenReturn(assignments);

        List<IUserSummaryProjection> result = sut.attach(summaries);

        assertThat(byId(result, USER_1).getRoles()).containsExactly(UserRole.ADMIN);
        assertThat(byId(result, USER_2).getRoles())
                .containsExactlyInAnyOrder(UserRole.TEAM_LEAD, UserRole.CHANGE_LEAD);
    }

    @Test
    @DisplayName("should default to an empty role set for a user with no role assignments")
    void should_default_to_empty_roles_when_user_has_none() {
        when(jpaRepository.findRoleAssignmentsByUserIds(anyList())).thenReturn(List.of());

        List<IUserSummaryProjection> result = sut.attach(List.of(summaryOf(USER_1)));

        assertThat(result.get(0).getRoles()).isEmpty();
    }

    @Test
    @DisplayName("should never query roles for an empty summary list")
    void should_not_query_roles_for_empty_list() {
        List<IUserSummaryProjection> result = sut.attach(List.of());

        assertThat(result).isEmpty();
        verify(jpaRepository, never()).findRoleAssignmentsByUserIds(anyList());
    }

    private IUserSummaryProjection byId(List<IUserSummaryProjection> summaries, UUID id) {
        return summaries.stream().filter(s -> s.getId().equals(id)).findFirst().orElseThrow();
    }
}
