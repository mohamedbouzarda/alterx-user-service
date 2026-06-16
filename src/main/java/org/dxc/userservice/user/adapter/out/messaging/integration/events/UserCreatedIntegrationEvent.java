package org.dxc.userservice.user.adapter.out.messaging.integration.events;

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
public record UserCreatedIntegrationEvent(
        UUID      userId,
        String    externalAuthId,
        String    firstName,
        String    lastName,
        String    email,
        String    phone,
        LocalDate birthday,
        Instant   occurredOn
) {}
