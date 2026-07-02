package org.dxc.userservice.user.domain.enums;

/**
 * Represents the available Keycloak realm roles in the Singularity platform.
 *
 * <p>These roles map 1-to-1 to Keycloak realm roles. When a role is assigned or
 * revoked via the User Service, the Keycloak Admin Client synchronizes the change
 * in the realm so that JWT tokens issued after the change carry the updated roles.
 *
 * <p>Role capabilities:
 * <ul>
 *   <li>{@code ADMIN}            — full platform administration (user management, config)</li>
 *   <li>{@code CHANGE_LEAD}      — owns and drives Changes through their lifecycle</li>
 *   <li>{@code TEAM_LEAD}        — reviews and executes Actions assigned to their team</li>
 *   <li>{@code OUTSOURCING_MANAGER} — reviews submitted Changes and records approval decisions</li>
 *   <li>{@code CHANGE_MANAGER}   — oversight role: monitors all changes across the platform</li>
 *   <li>{@code INCIDENT_MANAGER} — manages Incidents and links them to Changes</li>
 * </ul>
 *
 * <p>A user may hold multiple roles simultaneously (e.g. CHANGE_LEAD + TEAM_LEAD).
 * Role combinations are not restricted at the domain level — business policy is
 * enforced by the Admin assigning roles via the API.
 */
public enum UserRole {
    ADMIN,
    CHANGE_LEAD,
    TEAM_LEAD,
    OUTSOURCING_MANAGER,
    CHANGE_MANAGER,
    INCIDENT_MANAGER
}