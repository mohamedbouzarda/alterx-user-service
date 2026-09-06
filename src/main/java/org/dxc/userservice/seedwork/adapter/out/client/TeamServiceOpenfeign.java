package org.dxc.userservice.seedwork.adapter.out.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class TeamServiceOpenfeign implements ITeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamServiceOpenfeign.class);
    private static final String FIND_BY_ID_RESILIENCE   = "org-service_findTeamById";
    private static final String FIND_BY_IDS_RESILIENCE  = "org-service_findTeamsByIds";
    private static final String GET_HIERARCHY_RESILIENCE = "org-service_getTeamHierarchy";

    private final TeamServiceOpenfeignClient client;

    public TeamServiceOpenfeign(TeamServiceOpenfeignClient client) {
        this.client = client;
    }

    @Override
    @CircuitBreaker(name = FIND_BY_ID_RESILIENCE, fallbackMethod = "findTeamByIdFallback")
    @Retry(name = FIND_BY_ID_RESILIENCE)
    @RateLimiter(name = FIND_BY_ID_RESILIENCE)
    public Optional<TeamResponse> findTeamById(String teamId) {
        return Optional.ofNullable(client.getTeamById(teamId));
    }

    public Optional<TeamResponse> findTeamByIdFallback(String teamId, Throwable ex) {
        log.warn("org-service unavailable for teamId [{}] — returning empty. Cause: {}",
                teamId, ex.getMessage());
        return Optional.empty();
    }

    @Override
    @CircuitBreaker(name = FIND_BY_IDS_RESILIENCE, fallbackMethod = "findTeamsByIdsFallback")
    @Retry(name = FIND_BY_IDS_RESILIENCE)
    @RateLimiter(name = FIND_BY_IDS_RESILIENCE)
    public List<TeamResponse> findTeamsByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) return Collections.emptyList();
        return client.getTeamsByIds(ids);
    }

    public List<TeamResponse> findTeamsByIdsFallback(List<String> ids, Throwable ex) {
        log.warn("org-service unavailable for batch teamIds {} — returning empty list. Cause: {}",
                ids, ex.getMessage());
        return Collections.emptyList();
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
