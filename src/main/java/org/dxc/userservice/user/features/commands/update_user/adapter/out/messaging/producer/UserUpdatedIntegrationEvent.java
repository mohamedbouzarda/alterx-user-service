package org.dxc.userservice.user.features.commands.update_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.UserUpdatedEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User's profile is updated.
 * Consumed by: Audit Service.
 */
@PublishToOutbox(
        domainEvent = UserUpdatedEvent.class,
        eventType = "USER_UPDATED",
        mapper = UserUpdatedIntegrationEventMapper.class
)
public record UserUpdatedIntegrationEvent(
        UUID userId,
        String    firstName,
        String    lastName,
        String    email,
        String    phone,
        LocalDate birthday,
        Instant   occurredOn
) {}
