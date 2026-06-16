package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when an admin requests a password reset for a user.
 * Consumed by: Outbox → Kafka → send_account_setup_email consumer
 * which sends a Keycloak UPDATE_PASSWORD action email.
 */
public final class PasswordResetRequestedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;

    public PasswordResetRequestedEvent(UUID userId, ExternalAuthId externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
}
