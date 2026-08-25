package org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application;

/**
 * Command payload for the cleanup published outbox events use case.
 *
 * @param retentionDays retention period in days
 *
 */
public record CleanupPublishedOutboxEventsCommand(
        int retentionDays
) {
}
