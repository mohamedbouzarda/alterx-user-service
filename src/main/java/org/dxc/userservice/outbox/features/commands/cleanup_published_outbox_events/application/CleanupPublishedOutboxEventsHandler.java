package org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application;

import org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application.port.in.ICleanupPublishedOutboxEventsHandler;
import org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application.port.out.ICleanupPublishedOutboxEvents;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Application handler for the cleanup published outbox events use case.
 *
 */
public class CleanupPublishedOutboxEventsHandler implements ICleanupPublishedOutboxEventsHandler {

    ICleanupPublishedOutboxEvents cleanupPublishedOutboxEvents;

    public CleanupPublishedOutboxEventsHandler(ICleanupPublishedOutboxEvents cleanupPublishedOutboxEvents) {
        this.cleanupPublishedOutboxEvents = cleanupPublishedOutboxEvents;
    }
    /**
     * Executes the application request.
     *
     * @param command command to handle
     */
    @Override
    public void handle(CleanupPublishedOutboxEventsCommand command) {
        int retentionDays = command.retentionDays();
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        cleanupPublishedOutboxEvents.cleanupPublishedOutboxEvents(cutoff);
    }
}
