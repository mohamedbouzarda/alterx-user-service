package org.dxc.userservice.shared.adapter.out.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Feign adapter implementing {@link ITeamService}.
 *
 * <p>Wraps every call with a circuit breaker, retry, and rate limiter
 * (all named {@code org-service_findTeamById}) so each resilience concern
 * can be tuned independently in {@code application.yml}.
 *
 * <p>If org-service is unreachable or the circuit is open, the fallback
 * returns {@code Optional.empty()} — callers receive null team info instead
 * of an exception, keeping the user-service response intact.
 */
@Component
public class TeamServiceOpenfeign implements ITeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamServiceOpenfeign.class);
    private static final String RESILIENCE_NAME = "org-service_findTeamById";

    private final TeamServiceOpenfeignClient client;

    public TeamServiceOpenfeign(TeamServiceOpenfeignClient client) {
        this.client = client;
    }

    @Override
    @CircuitBreaker(name = RESILIENCE_NAME, fallbackMethod = "findTeamByIdFallback")
    @Retry(name = RESILIENCE_NAME)
    @RateLimiter(name = RESILIENCE_NAME)
    public Optional<TeamResponse> findTeamById(String teamId) {
        return Optional.ofNullable(client.getTeamById(teamId));
    }

    public Optional<TeamResponse> findTeamByIdFallback(String teamId, Throwable ex) {
        log.warn("org-service unavailable for teamId [{}] — returning empty. Cause: {}",
                teamId, ex.getMessage());
        return Optional.empty();
    }
}
