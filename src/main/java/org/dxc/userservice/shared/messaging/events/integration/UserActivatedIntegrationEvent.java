package org.dxc.userservice.shared.messaging.events.integration;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User account is activated.
 * Consumed by: Notification Service, Audit Service.
 */
public record UserActivatedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}
