package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a Keycloak realm role is assigned to a User.
 * The Keycloak adapter listens and calls the Admin API to synchronize.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class RoleAssignedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;
    private final UserRole role;

    public RoleAssignedEvent(UUID userId, ExternalAuthId externalAuthId, UserRole role, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
        this.role = role;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
    public UserRole getRole()         { return role; }
}