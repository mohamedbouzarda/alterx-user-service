package org.dxc.userservice.outbox.domain.entities;

import org.dxc.userservice.outbox.domain.valueobjects.AggregateId;
import org.dxc.userservice.outbox.domain.valueobjects.EventType;
import org.dxc.userservice.outbox.domain.valueobjects.OccurredOn;
import org.dxc.userservice.outbox.domain.valueobjects.Payload;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidEntityStateTransitionException;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain entity representing a message staged for publication through the
 * transactional outbox.
 *
 * <p>An outbox event starts unpublished. Once marked as published, the entity
 * records the publication timestamp and cannot be marked again.</p>
 */
public final class OutboxEvent {
    private final UUID id;
    private final EventType eventType;
    private final AggregateId<Object> aggregateId;
    private final Payload payload;
    private final OccurredOn occurredOn;
    private boolean published;
    private Instant publishedAt;

    private OutboxEvent(UUID id,
                        EventType eventType,
                        AggregateId<Object> aggregateId,
                        Payload payload,
                        OccurredOn occurredOn,
                        boolean published,
                        Instant publishedAt
    ) {
        this.id = id;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.occurredOn = occurredOn;
        this.published = published;
        this.publishedAt = publishedAt;
    }

    /**
     * Creates a new unpublished outbox event.
     *
     * @param id outbox event identifier
     * @param eventType source event type
     * @param aggregateId source aggregate identifier
     * @param payload serialized event payload
     * @param occurredOn source event occurrence timestamp
     * @return unpublished outbox event
     */
    public static OutboxEvent create(
            UUID id,
            EventType eventType,
            AggregateId<Object> aggregateId,
            Payload payload,
            OccurredOn occurredOn
    ) {
        return new OutboxEvent(id,
                eventType,
                aggregateId,
                payload,
                occurredOn,
                false,
                null
        );
    }

    /**
     * Reconstitutes an outbox event from persistence without changing state.
     *
     * @param id outbox event identifier
     * @param eventType source event type
     * @param aggregateId source aggregate identifier
     * @param payload serialized event payload
     * @param occurredOn source event occurrence timestamp
     * @param published whether the message has already been published
     * @param publishedAt publication timestamp, or {@code null} if unpublished
     * @return reconstituted outbox event
     */
    public static OutboxEvent reconstitute(
            UUID id,
            EventType eventType,
            AggregateId<Object> aggregateId,
            Payload payload,
            OccurredOn occurredOn,
            boolean published,
            Instant publishedAt
    ) {
        return new OutboxEvent(id,
                eventType,
                aggregateId,
                payload,
                occurredOn,
                published,
                publishedAt
        );
    }

    /**
     * Marks this outbox event as published.
     *
     * @throws InvalidEntityStateTransitionException if the event was already
     *                                               published
     */
    public void markPublished() {
        requireUnpublished();
        this.published = true;
        this.publishedAt = Instant.now();
    }

    private void requireUnpublished() {
        if (isPublished())
            throw new InvalidEntityStateTransitionException("Event already published");
    }

    /**
     * Returns whether this event has already been published.
     *
     * @return {@code true} when published
     */
    public boolean isPublished() {
        return published;
    }

    /**
     * Returns the outbox event identifier.
     *
     * @return event identifier
     */
    public UUID getId() {
        return id;
    }

    /**
     * Returns the source event type.
     *
     * @return event type
     */
    public EventType getEventType() {
        return eventType;
    }

    /**
     * Returns the source aggregate identifier.
     *
     * @return aggregate identifier
     */
    public AggregateId<Object> getAggregateId() {
        return aggregateId;
    }

    /**
     * Returns the serialized payload.
     *
     * @return event payload
     */
    public Payload getPayload() {
        return payload;
    }

    /**
     * Returns when the source event occurred.
     *
     * @return occurrence timestamp
     */
    public OccurredOn getOccurredOn() {
        return occurredOn;
    }

    /**
     * Returns the publication timestamp.
     *
     * @return timestamp when published, or {@code null} if unpublished
     */
    public Instant getPublishedAt() {
        return publishedAt;
    }
}
