package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User account is deactivated.
 * Consumed by: Notification Service, Audit Service.
 */
public record UserDeactivatedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}