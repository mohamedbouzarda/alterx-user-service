package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.util.Set;
import java.util.UUID;

/**
 * Filter parameters for the FilterUsers use case.
 * All fields are optional — null means "no filter on this field".
 *
 * <p>{@code roles} matches with OR semantics: a user is included if they
 * hold at least one of the given roles.
 *
 * <p>{@code excludeUserId} is not a user-supplied filter — it is always set
 * by {@code FilterUsersController} to the caller's own internal ID, so an
 * admin can never see (and therefore never select) their own row in the
 * Users list. This is the first line of defense against self-deletion; see
 * also the backend safety net in {@code DeleteUserHandler}/
 * {@code BulkDeleteUsersHandler}.
 *
 * <p>{@code teamIds} is likewise never client-supplied — {@code FilterUsersHandler}
 * sets it (alongside forcing {@code roles} to {@code {TEAM_LEAD}}) when the caller
 * is a CHANGE_LEAD, restricting results to the team(s) in the caller's own campus.
 * Distinct from {@code teamId} (singular), which stays a normal, client-supplied
 * exact-match filter for admins. An empty (non-null) set means "no team matches
 * the caller's campus" and must yield zero rows, not "no restriction" — see
 * {@code UserPredicateBuilder#teamIdIn}.
 *
 * <p>Pure application record — no framework dependency.
 * Translated to a QueryDSL predicate by {@code UserPredicateBuilder}
 * in the infrastructure adapter.
 */
public record UserFilter(
        String       firstName,
        String       lastName,
        String       email,
        UserStatus   status,
        Set<UserRole> roles,
        UUID         teamId,
        UUID         excludeUserId,
        Set<UUID>    teamIds
) {
    public static UserFilter empty() {
        return new UserFilter(null, null, null, null, null, null, null, null);
    }
}