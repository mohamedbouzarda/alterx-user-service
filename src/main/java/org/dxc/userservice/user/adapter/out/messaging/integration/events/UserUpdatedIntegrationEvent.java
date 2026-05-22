package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a User's profile is updated.
 * Consumed by: Audit Service.
 */
public record UserUpdatedIntegrationEvent(
        UUID      userId,
        String    firstName,
        String    lastName,
        String    phone,
        LocalDate birthday,
        Instant   occurredOn
) {}