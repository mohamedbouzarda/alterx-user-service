package org.dxc.userservice.seedwork.domain.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Convenience base class for all domain events in the User bounded context.
 *
 * <p>Provides auto-generated {@code eventId} and stores {@code occurredOn} and
 * {@code aggregateRootId}. Concrete events extend this class and add their own
 * business-specific fields via a constructor.
 *
 * <h3>Why auto-generate eventId here?</h3>
 * <p>Each event instance represents one unique fact that happened in the system.
 * Generating the UUID at construction time guarantees uniqueness without requiring
 * the caller to provide it. The Outbox table uses this ID as its primary key,
 * which also provides idempotency — replaying the same in-memory event object
 * cannot insert a duplicate row.
 *
 * <h3>No framework, no Lombok</h3>
 * <p>This class belongs to the domain layer and must remain 100% framework-free.
 * All fields are set in the constructor; no setters exist.
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * public final class UserCreatedEvent extends AbstractDomainEvent<UUID> {
 *
 *     private final String email;
 *
 *     public UserCreatedEvent(UUID userId, String email, Instant occurredOn) {
 *         super(userId, occurredOn);
 *         this.email = email;
 *     }
 *
 *     public String getEmail() { return email; }
 * }
 * }</pre>
 */
public abstract class AbstractDomainEvent<ID> implements IDomainEvent {

    private final UUID eventId = UUID.randomUUID();
    private final ID aggregateRootId;
    private final Instant occurredOn;

    /**
     * @param aggregateRootId the ID of the Aggregate Root that raised this event (never null)
     * @param occurredOn      the UTC instant at which the business operation occurred (never null)
     */
    protected AbstractDomainEvent(ID aggregateRootId, Instant occurredOn) {
        this.aggregateRootId = aggregateRootId;
        this.occurredOn = occurredOn;
    }

    @Override
    public UUID getEventId() {
        return eventId;
    }

    @Override
    public Instant getOccurredOn() {
        return occurredOn;
    }

    @Override
    public ID getAggregateRootId() {
        return aggregateRootId;
    }
}
