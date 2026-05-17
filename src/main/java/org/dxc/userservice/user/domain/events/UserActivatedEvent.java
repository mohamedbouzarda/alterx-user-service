package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is re-activated.
 * The Keycloak adapter listens and re-enables the Keycloak account.
 * Consumed by: Outbox → Kafka → Notification Service, Audit Service.
 */
public final class UserActivatedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public UserActivatedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}