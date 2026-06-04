package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is soft-deleted.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class UserDeletedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public UserDeletedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}