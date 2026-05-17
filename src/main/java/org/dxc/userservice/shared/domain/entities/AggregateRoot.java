package org.dxc.userservice.shared.domain.entities;

import org.dxc.userservice.shared.domain.events.IDomainEvent;

import java.util.*;

/**
 * Base class for all Aggregate Roots in the User bounded context.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Hold the aggregate's identity (typed via generic ID)</li>
 *   <li>Accumulate domain events raised during a business operation</li>
 *   <li>Expose {@link #pullDomainEvents()} so the application layer can
 *       dispatch events to the Outbox after each command</li>
 * </ul>
 *
 * <h3>Design constraints</h3>
 * <ul>
 *   <li><strong>No Spring</strong> — this class must remain framework-free.
 *       It belongs to the domain layer, which has zero infrastructure dependencies.</li>
 *   <li><strong>No Lombok</strong> — same reason. Getters are hand-written.</li>
 *   <li><strong>LinkedHashMap</strong> — events are keyed by their {@code eventId} (UUID)
 *       to guarantee uniqueness and preserve insertion order. Using a Map instead of a List
 *       prevents the same event from being raised twice in a single command execution.</li>
 * </ul>
 *
 * <h3>Event lifecycle (per command)</h3>
 * <pre>
 *   1. Domain method (e.g. User.create()) calls raiseDomainEvents(new UserCreatedEvent(...))
 *   2. Handler calls eventPublisher.publishAll(user.pullDomainEvents())
 *   3. pullDomainEvents() returns a snapshot and clears the internal map
 *   4. OutboxEventPublisher writes each event to the outbox_events table
 * </pre>
 *
 * @param <ID> the type of the aggregate's primary identifier (e.g. {@code UUID})
 */
public abstract class AggregateRoot<ID> {

    protected final ID id;
    private final Map<UUID, IDomainEvent> domainEvents;

    protected AggregateRoot(ID id) {
        this.id = id;
        this.domainEvents = new LinkedHashMap<>();
    }

    public ID getId() {
        return id;
    }

    /**
     * Returns an immutable snapshot of all accumulated domain events,
     * then clears the internal event store.
     *
     * <p>Called by the application layer (Handler) after a successful command
     * to forward events to {@code IEventPublisher → OutboxEventPublisher}.
     * The snapshot is immutable to prevent accidental mutation after the pull.
     *
     * @return ordered, immutable list of domain events (may be empty)
     */
    public List<IDomainEvent> pullDomainEvents() {
        List<IDomainEvent> snapshot = List.copyOf(domainEvents.values());
        clearDomainEvents();
        return snapshot;
    }

    /**
     * Raises one or more domain events within the current business operation.
     * Duplicate events (same {@code eventId}) are silently ignored — the first
     * registration wins, preserving insertion order.
     *
     * @param events one or more domain events to accumulate
     */
    public void raiseDomainEvents(IDomainEvent... events) {
        Arrays.stream(events)
                .forEach(event -> this.domainEvents.put(event.getEventId(), event));
    }

    /**
     * Returns the domain event registered under the given {@code eventId}, if present.
     * Useful for inspecting internal state during unit tests.
     *
     * @param eventId the UUID of the event to look up
     * @return an {@link Optional} containing the event, or empty if not found
     */
    public Optional<IDomainEvent> getDomainEventById(UUID eventId) {
        return Optional.ofNullable(domainEvents.get(eventId));
    }

    /**
     * Removes a single domain event by its {@code eventId}.
     * Useful when a subsequent business rule cancels a previously raised event
     * within the same command execution.
     *
     * @param eventId the UUID of the event to remove
     */
    public void removeDomainEventById(UUID eventId) {
        domainEvents.remove(eventId);
    }

    /**
     * Removes the given domain events from the internal store.
     *
     * @param events the events to remove
     */
    public void removeDomainEvents(IDomainEvent... events) {
        Arrays.stream(events)
                .forEach(event -> this.domainEvents.remove(event.getEventId()));
    }

    /**
     * Returns {@code true} if an event with the given {@code eventId}
     * has already been raised in the current command execution.
     *
     * @param eventId the UUID to check
     * @return {@code true} if the event is present, {@code false} otherwise
     */
    public boolean containsDomainEvent(UUID eventId) {
        return domainEvents.containsKey(eventId);
    }

    /**
     * Clears all accumulated domain events.
     * Called internally by {@link #pullDomainEvents()} after snapshotting.
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }
}