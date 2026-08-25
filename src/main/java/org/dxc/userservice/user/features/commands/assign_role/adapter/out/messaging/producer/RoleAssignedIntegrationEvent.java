package org.dxc.userservice.user.features.commands.assign_role.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.RoleAssignedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a role is assigned to a User.
 * Consumed by: Audit Service.
 */
@PublishToOutbox(
        domainEvent = RoleAssignedEvent.class,
        eventType = "ROLE_ASSIGNED",
        mapper = RoleAssignedIntegrationEventMapper.class
)
public record RoleAssignedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        String  role,
        Instant occurredOn
) {}
