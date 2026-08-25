package org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application.port.out;

import java.time.Instant;

/**
 * Feature port for the cleanup published outbox events use case.
 *
 */
public interface ICleanupPublishedOutboxEvents {
    int cleanupPublishedOutboxEvents(Instant cutoff);
}
