package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.seedwork.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.enums.UserRole;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a role is revoked from a User.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class RoleRevokedEvent extends AbstractDomainEvent<UUID> {

    private final String   externalAuthId;
    private final UserRole role;

    public RoleRevokedEvent(UUID userId, String externalAuthId, UserRole role, Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
        this.role           = role;
    }

    public String   getExternalAuthId() { return externalAuthId; }
    public UserRole getRole()           { return role; }
}
