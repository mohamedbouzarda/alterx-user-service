package org.dxc.userservice.user.features.queries.shared.dto;

import java.util.Set;
import java.util.UUID;

/**
 * Minimal identity and authorization facts response DTO. Returned by:
 *   GET /users/{id}/access-context
 *
 * Shape matches change-service's UserAccessContext record exactly —
 * consumed by its AssignTeamLeadHandler to validate a team lead's
 * access before assignment.
 */
public record UserAccessContextResponse(UUID id, boolean active, Set<String> roles) {}
