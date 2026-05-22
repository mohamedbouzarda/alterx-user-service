package org.dxc.userservice.user.adapter.out.messaging.integration.events;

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