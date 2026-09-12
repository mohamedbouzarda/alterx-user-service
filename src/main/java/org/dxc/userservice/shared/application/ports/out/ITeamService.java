package org.dxc.userservice.shared.application.ports.out;

import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;

import java.util.Optional;

/**
 * Output port — contract for fetching team data from the org-service.
 *
 * <p>Belongs to the application layer: handlers depend on this interface,
 * never on the concrete Feign adapter. If org-service is unavailable the
 * adapter returns an empty result via its fallback — callers must
 * handle the absent case gracefully (null-safe, non-crashing).
 */
public interface ITeamService {
    Optional<TeamHierarchyResponse> getTeamHierarchy(String teamId);
}
