package org.dxc.userservice.user.adapter.out.messaging.integration.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Integration Event published to Kafka when a new User is created.
 * Consumed by: Notification Service (welcome email), Audit Service.
 *
 * <p>Only primitives and standard Java types — no Value Objects, no domain enums.
 * This guarantees consumers can deserialize without depending on the User Service domain.
 */
public record UserCreatedIntegrationEvent(
        UUID    userId,
        String  firstName,
        String  lastName,
        String  email,
        String  phone,
        LocalDate birthday,
        Instant occurredOn
) {}