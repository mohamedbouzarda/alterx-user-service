package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User account is deactivated.
 * The Keycloak adapter listens and disables the Keycloak account
 * so the user cannot authenticate until reactivated.
 * Consumed by: Outbox → Kafka → Notification Service, Audit Service.
 */
public final class UserDeactivatedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public UserDeactivatedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}