package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User is soft-deleted.
 * Consumed by: Audit Service.
 */
public record UserDeletedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}