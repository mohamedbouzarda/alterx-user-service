package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.seedwork.domain.events.AbstractDomainEvent;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when an admin requests a password reset for a user.
 * Consumed by: Outbox → Kafka → send_account_setup_email consumer
 * which sends a Keycloak UPDATE_PASSWORD action email.
 */
public final class PasswordResetRequestedEvent extends AbstractDomainEvent<UUID> {

    private final String externalAuthId;

    public PasswordResetRequestedEvent(UUID userId, String externalAuthId, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
    }

    public String getExternalAuthId() { return externalAuthId; }
}
