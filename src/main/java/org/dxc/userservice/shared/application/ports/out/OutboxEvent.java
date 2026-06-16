package org.dxc.userservice.shared.application.ports.out;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable data transfer object representing a single row in the
 * {@code outbox_events} table.
 *
 * <p>This record is the contract between the application layer
 * ({@link IOutboxRepository}) and the infrastructure layer (JPA adapter).
 * It carries no JPA annotations — it belongs to the application layer.
 *
 * @param id           unique event ID — used as the outbox row PK (idempotency)
 * @param eventType    simple class name of the Integration Event
 *                     (e.g. {@code "UserCreatedIntegrationEvent"})
 * @param topic        Kafka topic name set at write time — eliminates the need for
 *                     a second event-type switch in the polling publisher
 * @param aggregateId  ID of the Aggregate Root that raised the event — typed
 *                     as {@code Object} to stay agnostic of the concrete ID type
 * @param payload      JSON-serialized Integration Event payload
 * @param occurredOn   UTC instant when the business operation occurred
 */
public record OutboxEvent(
        UUID id,
        String eventType,
        String topic,
        Object aggregateId,
        String payload,
        Instant occurredOn
) {}