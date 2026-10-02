package org.dxc.userservice.user.features.queries.shared.projections;

import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.UUID;

/**
 * Spring Data JPA interface projection for a single (user, role) pair.
 *
 * <p>Used to attach roles to an already-paged list of {@link IUserSummaryProjection}
 * without joining {@code user_roles} into the paginated query itself — a join
 * there would multiply result rows (one per role) and break pagination counts.
 * Instead, this is fetched in a second query scoped to the exact IDs already
 * on the page, then grouped by {@code userId} in the adapter.
 */
public interface IUserRoleAssignmentProjection {
    UUID getUserId();

    UserRole getRole();
}
