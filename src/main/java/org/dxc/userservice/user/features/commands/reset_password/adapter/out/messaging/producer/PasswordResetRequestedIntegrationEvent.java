package org.dxc.userservice.user.features.commands.reset_password.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.PublishToOutbox;
import org.dxc.userservice.user.domain.events.PasswordResetRequestedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when an admin requests a password reset.
 * Consumed by: user-service (send_account_setup_email consumer).
 *
 * <p>Only primitives — no Value Objects.
 * externalAuthId is the Keycloak subject UUID needed to trigger the action email.
 */
@PublishToOutbox(
        domainEvent = PasswordResetRequestedEvent.class,
        eventType = "PASSWORD_RESET_REQUESTED",
        mapper = PasswordResetRequestedIntegrationEventMapper.class
)
public record PasswordResetRequestedIntegrationEvent(
        UUID userId,
        String  externalAuthId,
        Instant occurredOn
) {}
