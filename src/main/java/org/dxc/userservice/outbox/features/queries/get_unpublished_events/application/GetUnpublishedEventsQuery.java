package org.dxc.userservice.outbox.features.queries.get_unpublished_events.application;

/**
 * Query payload for the get unpublished events use case.
 *
 * @param limit maximum number of events to return
 *
 */
public record GetUnpublishedEventsQuery(
        int limit
) {
}
