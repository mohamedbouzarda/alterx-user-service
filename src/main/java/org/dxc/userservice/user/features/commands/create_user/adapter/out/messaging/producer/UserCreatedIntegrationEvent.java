package org.dxc.userservice.user.features.commands.create_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.UserCreatedEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a new User is created.
 * Consumed by: user-service (send_account_setup_email), Notification Service, Audit Service.
 *
 * <p>Only primitives and standard Java types — no Value Objects, no domain enums.
 * externalAuthId is included so the email consumer can call Keycloak directly
 * without an extra DB lookup.
 */
@PublishToOutbox(
        domainEvent = UserCreatedEvent.class,
        eventType = "USER_CREATED",
        mapper = UserCreatedIntegrationEventMapper.class
)
public record UserCreatedIntegrationEvent(
        UUID userId,
        String    externalAuthId,
        String    firstName,
        String    lastName,
        String    email,
        String    phone,
        LocalDate birthday,
        Instant   occurredOn
) {}
