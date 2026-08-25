package org.dxc.userservice.outbox.domain.repository;


import org.dxc.userservice.outbox.domain.entities.OutboxEvent;

import java.util.Optional;
import java.util.UUID;

/**
 * Domain repository contract for storing and retrieving outbox events.
 *
 * <p>The interface belongs to the domain layer; persistence implementations live
 * in adapters.</p>
 */
public interface IOutboxEventRepository {

    /**
     * Finds an outbox event by its identifier.
     *
     * @param eventId outbox event identifier
     * @return the event if it exists
     */
    Optional<OutboxEvent> findById(UUID eventId);

    /**
     * Persists an outbox event.
     *
     * @param event event to save
     * @return saved event
     */
    OutboxEvent save(OutboxEvent event);
}
