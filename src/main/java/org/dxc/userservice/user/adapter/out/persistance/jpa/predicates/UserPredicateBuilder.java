package org.dxc.userservice.user.adapter.out.persistance.jpa.predicates;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.Expressions;
import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.QUserJpaEntity;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.util.Set;
import java.util.UUID;

/**
 * Builds type-safe QueryDSL predicates for dynamic User filtering.
 *
 * <p>Used by the {@code FilterUsers} read adapter to compose WHERE clauses
 * from optional filter parameters without string concatenation or reflection.
 * Each filter condition is only added if the corresponding parameter is non-null.
 *
 * <p>{@link QUserJpaEntity} is the APT-generated Q-class for {@link
 * UserJpaEntity}.
 * It is generated at compile time by the QueryDSL annotation processor
 * configured in {@code pom.xml}.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * Predicate predicate = UserPredicateBuilder.builder()
 *     .firstName("Fatima")
 *     .status(UserStatus.ACTIVE)
 *     .roles(Set.of(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD))
 *     .build();
 * repository.findAll(predicate, pageable);
 * }</pre>
 */
public final class UserPredicateBuilder {

    private static final QUserJpaEntity USER = QUserJpaEntity.userJpaEntity;

    private final BooleanBuilder builder = new BooleanBuilder();

    private UserPredicateBuilder() {
    }

    public static UserPredicateBuilder builder() {
        return new UserPredicateBuilder();
    }

    /**
     * Filters by first name — case-insensitive contains.
     */
    public UserPredicateBuilder firstName(String firstName) {
        if (firstName != null && !firstName.isBlank())
            builder.and(USER.firstName.containsIgnoreCase(firstName.strip()));
        return this;
    }

    /**
     * Filters by last name — case-insensitive contains.
     */
    public UserPredicateBuilder lastName(String lastName) {
        if (lastName != null && !lastName.isBlank())
            builder.and(USER.lastName.containsIgnoreCase(lastName.strip()));
        return this;
    }

    /**
     * Filters by email — case-insensitive contains.
     * Useful for partial email search (e.g. searching by domain).
     */
    public UserPredicateBuilder email(String email) {
        if (email != null && !email.isBlank())
            builder.and(USER.email.containsIgnoreCase(email.strip()));
        return this;
    }

    /**
     * Filters by exact account status.
     */
    public UserPredicateBuilder status(UserStatus status) {
        if (status != null)
            builder.and(USER.status.eq(status));
        return this;
    }

    /**
     * Filters by role membership — returns users who hold at least one of
     * the given roles (OR semantics across the set).
     */
    public UserPredicateBuilder roles(Set<UserRole> roles) {
        if (roles != null && !roles.isEmpty()) {
            BooleanBuilder roleBuilder = new BooleanBuilder();
            for (UserRole role : roles)
                roleBuilder.or(USER.roles.contains(role));
            builder.and(roleBuilder);
        }
        return this;
    }

    /**
     * Filters by exact team assignment.
     */
    public UserPredicateBuilder teamId(UUID teamId) {
        if (teamId != null)
            builder.and(USER.teamId.eq(teamId));
        return this;
    }

    /**
     * Filters by team membership among a set of candidate teams — used to
     * scope a CHANGE_LEAD's results to the team(s) in their own campus. Unlike
     * every other predicate here, {@code null} and "empty" are NOT the same:
     * {@code null} means "no restriction" (skipped, as usual), but an empty
     * set is a deliberate "nothing matches" (the caller's campus has no
     * eligible teams) and must force zero rows rather than being ignored.
     */
    public UserPredicateBuilder teamIdIn(Set<UUID> teamIds) {
        if (teamIds == null)
            return this;
        builder.and(teamIds.isEmpty() ? Expressions.FALSE : USER.teamId.in(teamIds));
        return this;
    }

    /**
     * Excludes a single user by ID — used to keep the authenticated caller
     * out of their own Users list, so they can never select themselves for
     * (bulk) deletion. See {@code UserFilter#excludeUserId}.
     */
    public UserPredicateBuilder excludeId(UUID id) {
        if (id != null)
            builder.and(USER.id.ne(id));
        return this;
    }

    /**
     * Builds the final predicate. Returns {@code null} if no conditions were added,
     * which causes QueryDSL to return all rows (equivalent to no WHERE clause).
     */
    public Predicate build() {
        return builder.hasValue() ? builder.getValue() : null;
    }
}
