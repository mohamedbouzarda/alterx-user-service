package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a role is assigned to a User.
 * Consumed by: Audit Service.
 */
public record RoleAssignedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        String  role,
        Instant occurredOn
) {}