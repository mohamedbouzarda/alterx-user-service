package org.dxc.userservice.user.domain.repository;

import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.util.Optional;
import java.util.UUID;

/**
 * Output port: persistence contract for the User aggregate.
 *
 * <p>This interface belongs to the domain layer — it defines WHAT persistence
 * operations the application needs, without specifying HOW they are implemented.
 * The infrastructure implementation is {@code UserWriteJpaRepositoryAdapter}.
 *
 * <p>Read operations (filtering, pagination, projections) are intentionally
 * excluded here. Following the CQRS pattern, reads go through dedicated
 * Read Model ports defined per query feature
 * (e.g. {@code IGetUserByIdReadModel}, {@code IFilterUsersReadModel}).
 * This keeps the write model lean and avoids mixing command and query concerns.
 *
 * <h3>Transaction contract</h3>
 * <p>All methods are called from within a transaction managed by
 * {@code TransactionalDecoratorProcessor}. Implementations must NOT
 * open their own transactions.
 */
public interface IUserRepository {

    /**
     * Persists a new User aggregate or updates an existing one.
     * Handles both creation and updates — the infrastructure layer
     * delegates to {@code save()} on the JPA repository.
     *
     * @param user the User aggregate to persist (never null)
     */
    void save(User user);

    /**
     * Returns the User aggregate for the given internal UUID, if it exists.
     * Used by command handlers that need to load and mutate the aggregate.
     *
     * @param id the internal UUID of the user
     * @return an {@link Optional} containing the aggregate, or empty if not found
     */
    Optional<User> findById(UUID id);

    /**
     * Returns the User aggregate for the given email address, if it exists.
     * Used during user creation to enforce email uniqueness before calling
     * the identity provider.
     *
     * @param email the validated email Value Object
     * @return an {@link Optional} containing the aggregate, or empty if not found
     */
    Optional<User> findByEmail(Email email);

    /**
     * Returns the User aggregate linked to the given identity provider subject ID.
     * Used when processing inbound IdP events or correlating with external systems.
     *
     * @param externalAuthId the IdP subject UUID
     * @return an {@link Optional} containing the aggregate, or empty if not found
     */
    Optional<User> findByExternalAuthId(ExternalAuthId externalAuthId);

    /**
     * Returns {@code true} if a user with the given email already exists.
     * Used as a fast existence check before calling the identity provider —
     * cheaper than {@link #findByEmail(Email)} since it avoids loading the full aggregate.
     *
     * @param email the validated email Value Object
     * @return {@code true} if a user with this email exists, {@code false} otherwise
     */
    boolean existsByEmail(Email email);
}