package org.dxc.userservice.shared.application.ports.out;

import java.util.List;
import java.util.UUID;

/**
 * Output port for the Outbox Pattern.
 *
 * <p>The application layer uses this port to write domain events to the
 * {@code outbox_events} table atomically within the same database transaction
 * as the business operation. This guarantees that an event is never lost even
 * if Kafka is temporarily unavailable.
 *
 * <p>The infrastructure implementation is {@code JpaOutboxRepositoryAdapter}.
 * The {@code KafkaOutboxPublisher} scheduled job reads unpublished rows via
 * {@link #findUnpublished(int)} and marks them as published via
 * {@link #markPublished(UUID)} after a successful Kafka send.
 *
 * <h3>At-least-once delivery guarantee</h3>
 * <p>If the Kafka send succeeds but {@code markPublished} fails (e.g. DB crash),
 * the event will be re-sent on the next scheduler run. Consumers must be
 * idempotent and use the {@code eventId} UUID to deduplicate.
 */
public interface IOutboxRepository {

    /**
     * Persists a new outbox event row. Called inside the same transaction
     * as the business operation — never called standalone.
     *
     * @param event the event to persist (never null)
     */
    void save(OutboxEvent event);

    /**
     * Returns up to {@code limit} unpublished outbox events, ordered by
     * {@code occurred_on} ascending (oldest first).
     *
     * @param limit maximum number of rows to return
     * @return list of unpublished events (never null, may be empty)
     */
    List<OutboxEvent> findUnpublished(int limit);

    /**
     * Marks the event with the given {@code eventId} as successfully published
     * to Kafka. Sets {@code published = true} and {@code published_at = now()}.
     *
     * @param eventId the UUID of the event to mark as published
     */
    void markPublished(UUID eventId);
}