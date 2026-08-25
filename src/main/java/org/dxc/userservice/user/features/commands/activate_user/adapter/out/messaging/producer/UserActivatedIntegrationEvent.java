package org.dxc.userservice.user.features.commands.activate_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.UserActivatedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User account is activated.
 * Consumed by: Notification Service, Audit Service.
 */
@PublishToOutbox(
        domainEvent = UserActivatedEvent.class,
        eventType = "USER_ACTIVATED",
        mapper = UserActivatedIntegrationEventMapper.class
)
public record UserActivatedIntegrationEvent(
        UUID userId,
        String  externalAuthId,
        Instant occurredOn
) {}
