package org.dxc.userservice.outbox.features.commands.create_outbox_event.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Command payload for the create outbox event use case.
 *
 * @param id resource identifier
 * @param eventType outbox event type
 * @param aggregateId source aggregate identifier
 * @param payload serialized event payload
 * @param occurredOn event occurrence timestamp
 *
 */
public record CreateOutboxEventCommand(
        UUID id,
        String eventType,
        Object aggregateId,
        String payload,
        Instant occurredOn
) {
}
