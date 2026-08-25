package org.dxc.userservice.user.features.commands.revoke_role.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.RoleRevokedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a role is revoked from a User.
 * Consumed by: Audit Service.
 */
@PublishToOutbox(
        domainEvent = RoleRevokedEvent.class,
        eventType = "ROLE_REVOKED",
        mapper = RoleRevokedIntegrationEventMapper.class
)
public record RoleRevokedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        String  role,
        Instant occurredOn
) {}
