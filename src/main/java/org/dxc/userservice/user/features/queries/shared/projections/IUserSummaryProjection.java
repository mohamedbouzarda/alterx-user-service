package org.dxc.userservice.user.features.queries.shared.projections;

import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Spring Data JPA interface projection for paginated user lists.
 *
 * <p>Used by {@code IUserJpaRepository} queries that return lists of users
 * (FilterUsers, GetUsersByTeamIds). Avoids loading the full {@code UserJpaEntity}
 * with its EAGER {@code roles} collection — only the columns the UI needs
 * are fetched from the DB.
 *
 * <p>Spring Data generates a proxy at runtime that maps each getter to the
 * corresponding JPQL alias. Column aliases in queries must match getter names
 * exactly (camelCase → AS alias mapping).
 *
 * <p>This projection is shared across multiple query features — it lives in
 * {@code features/queries/shared/} to avoid duplication.
 */
public interface IUserSummaryProjection {
    UUID getId();

    String getFirstName();

    String getLastName();

    String getEmail();

    String getPhone();

    UserStatus getStatus();

    Instant getCreatedAt();

    UUID getTeamId();

    /** Object-storage key of the profile picture, or {@code null} if none is set. */
    String getProfilePicturePath();
}