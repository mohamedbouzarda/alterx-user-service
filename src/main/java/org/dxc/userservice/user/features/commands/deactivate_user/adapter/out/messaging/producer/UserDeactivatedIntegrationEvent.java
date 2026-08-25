package org.dxc.userservice.user.features.commands.deactivate_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.UserDeactivatedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User account is deactivated.
 * Consumed by: Notification Service, Audit Service.
 */
@PublishToOutbox(
        domainEvent = UserDeactivatedEvent.class,
        eventType = "USER_DEACTIVATED",
        mapper = UserDeactivatedIntegrationEventMapper.class
)
public record UserDeactivatedIntegrationEvent(
        UUID userId,
        String  externalAuthId,
        Instant occurredOn
) {}
