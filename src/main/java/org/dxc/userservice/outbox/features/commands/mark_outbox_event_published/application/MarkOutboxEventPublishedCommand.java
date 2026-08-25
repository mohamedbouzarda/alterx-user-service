package org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application;

import java.util.UUID;

/**
 * Command payload for the mark outbox event published use case.
 *
 * @param outboxEventId outbox event identifier
 *
 */
public record MarkOutboxEventPublishedCommand(
        UUID outboxEventId
) {
}
