package org.dxc.userservice.shared.messaging.events.integration;

import java.time.Instant;
import java.util.UUID;

/**
 * Integration Event published to Kafka when an admin requests a password reset.
 * Consumed by: user-service (send_account_setup_email consumer).
 *
 * <p>Only primitives — no Value Objects.
 * externalAuthId is the Keycloak subject UUID needed to trigger the action email.
 */
public record PasswordResetRequestedIntegrationEvent(
        UUID    userId,
        String  externalAuthId,
        Instant occurredOn
) {}
