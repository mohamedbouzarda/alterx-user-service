package org.dxc.userservice.shared.adapter.out.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;

import java.util.Optional;

@Component
public class TeamServiceOpenfeign implements ITeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamServiceOpenfeign.class);
    private static final String GET_HIERARCHY_RESILIENCE = "org-service_getTeamHierarchy";

    private final TeamServiceOpenfeignClient client;

    public TeamServiceOpenfeign(TeamServiceOpenfeignClient client) {
        this.client = client;
    }

    @Override
    @CircuitBreaker(name = GET_HIERARCHY_RESILIENCE, fallbackMethod = "getTeamHierarchyFallback")
    @Retry(name = GET_HIERARCHY_RESILIENCE)
    @RateLimiter(name = GET_HIERARCHY_RESILIENCE)
    public Optional<TeamHierarchyResponse> getTeamHierarchy(String teamId) {
        return Optional.ofNullable(client.getTeamHierarchy(teamId));
    }

    public Optional<TeamHierarchyResponse> getTeamHierarchyFallback(String teamId, Throwable ex) {
        log.warn("org-service unavailable for hierarchy of teamId [{}] — returning empty. Cause: {}: {}",
                teamId, ex.getClass().getSimpleName(), ex.getMessage());
        return Optional.empty();
    }
}
