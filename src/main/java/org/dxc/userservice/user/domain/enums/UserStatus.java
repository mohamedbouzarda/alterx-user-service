package org.dxc.userservice.user.domain.enums;

/**
 * Represents the lifecycle status of a User account.
 *
 * <p>State machine:
 * <pre>
 *   ACTIVE ──► INACTIVE
 *     ▲            │
 *     └────────────┘
 * </pre>
 *
 * <ul>
 *   <li>{@code ACTIVE}   — the user can authenticate and perform operations.</li>
 *   <li>{@code INACTIVE} — the user account is disabled. The Keycloak account
 *   <li>{@code DELETED} — the user account is disabled. The Keycloak account
 *       is also disabled synchronously. The user cannot log in until reactivated.</li>
 * </ul>
 */
public enum UserStatus {
    ACTIVE,
    INACTIVE,
    DELETED
}