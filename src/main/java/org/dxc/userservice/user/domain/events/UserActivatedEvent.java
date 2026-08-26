package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.seedwork.domain.events.AbstractDomainEvent;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is re-activated.
 * Consumed by: Outbox → Kafka → Notification Service, Audit Service.
 */
public final class UserActivatedEvent extends AbstractDomainEvent<UUID> {

    private final String externalAuthId;

    public UserActivatedEvent(UUID userId, String externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public String getExternalAuthId() { return externalAuthId; }
}
