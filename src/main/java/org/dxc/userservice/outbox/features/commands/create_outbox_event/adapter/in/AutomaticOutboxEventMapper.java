package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import org.dxc.userservice.seedwork.domain.events.IDomainEvent;

/**
 * Marker used by {@link PublishToOutbox} to select strict automatic record mapping.
 *
 * <p>The publisher never instantiates this type as a Spring bean.</p>
 */
public final class AutomaticOutboxEventMapper implements OutboxEventMapper<IDomainEvent, Object> {

    private AutomaticOutboxEventMapper() {
    }

    @Override
    public Object map(IDomainEvent domainEvent) {
        throw new UnsupportedOperationException("Automatic mapper marker must not be invoked directly");
    }
}
