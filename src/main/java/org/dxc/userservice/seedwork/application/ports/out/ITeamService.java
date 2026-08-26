package org.dxc.userservice.seedwork.application.ports.out;

import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.seedwork.query.dtos.TeamResponse;

import java.util.List;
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
    Optional<TeamResponse> findTeamById(String teamId);
    List<TeamResponse> findTeamsByIds(List<String> ids);
    Optional<TeamHierarchyResponse> getTeamHierarchy(String teamId);
}
