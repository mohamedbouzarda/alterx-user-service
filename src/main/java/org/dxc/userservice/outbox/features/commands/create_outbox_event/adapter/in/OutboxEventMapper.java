package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import org.dxc.userservice.seedwork.domain.events.IDomainEvent;

/**
 * Maps one domain event to its stable integration-event contract.
 *
 * <p>Implement this adapter contract when automatic record mapping cannot represent the required
 * transformation. Implementations belong in the producing feature's {@code adapter.out.messaging}
 * package and must be deterministic and side-effect free.</p>
 *
 * @param <D> source domain-event type
 * @param <I> target integration-event type
 */
@FunctionalInterface
public interface OutboxEventMapper<D extends IDomainEvent, I> {

    /**
     * Produces the external contract for a domain event.
     *
     * @param domainEvent source event raised by the aggregate
     * @return stable integration-event payload
     */
    I map(D domainEvent);
}
