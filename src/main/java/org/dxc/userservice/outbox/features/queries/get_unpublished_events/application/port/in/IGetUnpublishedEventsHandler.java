package org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.port.in;

import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.GetUnpublishedEventsQuery;
import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;

import java.util.List;

/**
 * Application handler for the get unpublished events use case.
 *
 */
public interface IGetUnpublishedEventsHandler extends IQueryHandler<List<OutboxEvent>, GetUnpublishedEventsQuery> {
}
