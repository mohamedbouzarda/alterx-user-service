package org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.port.out;

import org.dxc.userservice.outbox.domain.entities.OutboxEvent;

import java.util.List;

/**
 * Feature port for the find unpublished events use case.
 *
 */
public interface IFindUnpublishedEvents {
    List<OutboxEvent> findUnpublished(int limit);
}
