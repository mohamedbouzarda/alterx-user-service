package org.dxc.userservice.user.features.queries.shared.projections;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Decorates a base {@link IUserSummaryProjection} (no roles) with a
 * separately-fetched role set. Shared by every read adapter that needs to
 * attach roles to summaries without joining {@code user_roles} into the
 * driving query itself (a join there would multiply rows per role held).
 */
public record UserSummaryProjectionWithRoles(
        IUserSummaryProjection base, Set<UserRole> roles) implements IUserSummaryProjection {

    @Override public UUID getId() { return base.getId(); }
    @Override public String getExternalAuthId() { return base.getExternalAuthId(); }
    @Override public String getFirstName() { return base.getFirstName(); }
    @Override public String getLastName() { return base.getLastName(); }
    @Override public String getEmail() { return base.getEmail(); }
    @Override public String getPhone() { return base.getPhone(); }
    @Override public UserStatus getStatus() { return base.getStatus(); }
    @Override public Instant getCreatedAt() { return base.getCreatedAt(); }
    @Override public UUID getTeamId() { return base.getTeamId(); }
    @Override public String getProfilePicturePath() { return base.getProfilePicturePath(); }
    @Override public Set<UserRole> getRoles() { return roles; }
}
