package org.dxc.userservice.user.features.queries.shared;

import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.shared.projections.IUserRoleAssignmentProjection;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.dxc.userservice.user.features.queries.shared.projections.UserSummaryProjectionWithRoles;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Attaches each user's roles to an already-resolved list of summary
 * projections via a single extra query scoped to just those IDs — shared by
 * every read adapter that needs roles alongside a summary (FilterUsers,
 * ExportUsers) without joining {@code user_roles} into the driving query
 * itself, which would multiply rows per role held.
 */
@Component
public class UserRolesAttacher {

    private final IUserJpaRepository jpaRepository;

    public UserRolesAttacher(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    public List<IUserSummaryProjection> attach(List<IUserSummaryProjection> summaries) {
        if (summaries.isEmpty())
            return summaries;

        List<UUID> ids = summaries.stream().map(IUserSummaryProjection::getId).toList();

        Map<UUID, Set<UserRole>> rolesByUserId = jpaRepository.findRoleAssignmentsByUserIds(ids).stream()
                .collect(Collectors.groupingBy(
                        IUserRoleAssignmentProjection::getUserId,
                        Collectors.mapping(IUserRoleAssignmentProjection::getRole, Collectors.toSet())));

        return summaries.stream()
                .<IUserSummaryProjection>map(summary -> new UserSummaryProjectionWithRoles(
                        summary, rolesByUserId.getOrDefault(summary.getId(), Set.of())))
                .toList();
    }
}
