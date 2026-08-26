package org.dxc.userservice.seedwork.domain.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for all domain events in the User bounded context.
 *
 * <p>Design constraints:
 * <ul>
 *   <li>Deliberately kept as an interface — no abstract class, no framework coupling,
 *       no {@code Serializable} requirement.</li>
 *   <li>The domain layer owns this interface. Infrastructure layers (Kafka, Outbox)
 *       depend on it, never the other way around.</li>
 *   <li>{@code aggregateRootId} is typed {@code Object} to remain agnostic of the
 *       concrete ID type (UUID, String, etc.) used by each aggregate.</li>
 * </ul>
 *
 * <p>All concrete domain events extend {@link AbstractDomainEvent} rather than
 * implementing this interface directly.
 */
public interface IDomainEvent {

    /**
     * Unique identifier of this specific event instance.
     * Generated at construction time — never reused across retries.
     *
     * @return a non-null, unique UUID
     */
    UUID getEventId();

    /**
     * The wall-clock instant at which the business operation occurred.
     * Always stored as UTC — never use {@code LocalDateTime} here.
     *
     * @return a non-null {@link Instant}
     */
    Instant getOccurredOn();

    /**
     * The ID of the Aggregate Root that raised this event.
     * Typed as {@code Object} to avoid coupling this interface to a specific ID type.
     * Callers cast to the appropriate type (e.g. {@code UUID}) when needed.
     *
     * @return the aggregate's identifier (never null)
     */
    Object getAggregateRootId();
}