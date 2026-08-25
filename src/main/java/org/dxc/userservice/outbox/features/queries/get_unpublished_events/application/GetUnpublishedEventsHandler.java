package org.dxc.userservice.outbox.features.queries.get_unpublished_events.application;

import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.port.in.IGetUnpublishedEventsHandler;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.port.out.IFindUnpublishedEvents;

import java.util.List;

/**
 * Application handler for the get unpublished events use case.
 *
 */
public class GetUnpublishedEventsHandler implements IGetUnpublishedEventsHandler {

    private final IFindUnpublishedEvents findUnpublishedEvents;

    public GetUnpublishedEventsHandler(IFindUnpublishedEvents findUnpublishedEvents) {
        this.findUnpublishedEvents = findUnpublishedEvents;
    }
    /**
     * Executes the application request.
     *
     * @param query query parameters
     * @return handler result
     */
    @Override
    public List<OutboxEvent> handle(GetUnpublishedEventsQuery query) {
        return findUnpublishedEvents.findUnpublished(query.limit());
    }
}
