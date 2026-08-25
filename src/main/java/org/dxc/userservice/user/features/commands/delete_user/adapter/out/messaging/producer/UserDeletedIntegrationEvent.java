package org.dxc.userservice.user.features.commands.delete_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.UserDeletedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User is soft-deleted.
 * Consumed by: Audit Service.
 */
@PublishToOutbox(
        domainEvent = UserDeletedEvent.class,
        eventType = "USER_DELETED",
        mapper = UserDeletedIntegrationEventMapper.class
)
public record UserDeletedIntegrationEvent(
        UUID userId,
        String  externalAuthId,
        Instant occurredOn
) {}
