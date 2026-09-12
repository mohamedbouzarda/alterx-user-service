package org.dxc.userservice.shared.adapter.in.web.filters;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Correlates each HTTP request with its server-side log entries.
 *
 * <p>Ported from {@code alterx-change-service}'s filter of the same name — the
 * filter accepts a syntactically safe {@code X-Correlation-ID} supplied by a
 * caller or generates a UUID. It adds that value to SLF4J MDC for the lifetime
 * of the request, echoes it in the response, and always removes it before the
 * servlet thread is reused. The logging pattern in {@code logback-spring.xml}
 * reads the MDC value.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MdcCorrelationIdFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(MdcCorrelationIdFilter.class);
    private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("[A-Za-z0-9._:-]{1,128}");
    private static final Pattern SENSITIVE_QUERY_PARAMETER =
            Pattern.compile("(?i)(token|password|secret|key|authorization|credential|jwt|refresh_token|access_token)=");
    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    public static final String CORRELATION_ID_MDC_KEY = "correlationId";

    /**
     * Adds the request correlation identifier to MDC and emits a completion log after the chain.
     *
     * @param request current HTTP request
     * @param response HTTP servlet response
     * @param filterChain remaining servlet filter chain
     * @throws ServletException if the filter chain fails at the servlet layer
     * @throws IOException if request or response I/O fails
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String correlationId = Optional.ofNullable(request.getHeader(CORRELATION_ID_HEADER))
                .filter(h -> !h.isBlank())
                .filter(h -> SAFE_CORRELATION_ID.matcher(h).matches())
                .orElse(UUID.randomUUID().toString());
        long startedAt = System.nanoTime();

        MDC.put(CORRELATION_ID_MDC_KEY, correlationId);
        response.setHeader(CORRELATION_ID_HEADER, correlationId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            logRequestCompleted(request, response, startedAt);
            // CRITICAL: Always remove MDC keys. Thread pool reuse means a stale
            // correlationId from a previous request would appear in the next one.
            MDC.remove(CORRELATION_ID_MDC_KEY);
        }
    }

    private void logRequestCompleted(HttpServletRequest request,
                                     HttpServletResponse response,
                                     long startedAt) {
        long durationMs = (System.nanoTime() - startedAt) / 1_000_000;
        int status = response.getStatus();
        String method = request.getMethod();
        String path = request.getRequestURI();
        String query = request.getQueryString();
        String pathWithQuery = sanitizedPath(path, query);

        if (isLowValueOperationalEndpoint(path)) {
            log.debug("HTTP {} {} completed status={} durationMs={}",
                    method, pathWithQuery, status, durationMs);
            return;
        }

        if (status >= HttpStatus.INTERNAL_SERVER_ERROR.value()) {
            log.error("HTTP {} {} completed status={} durationMs={}",
                    method, pathWithQuery, status, durationMs);
        } else if (status >= HttpStatus.BAD_REQUEST.value()) {
            log.warn("HTTP {} {} completed status={} durationMs={}",
                    method, pathWithQuery, status, durationMs);
        } else {
            log.info("HTTP {} {} completed status={} durationMs={}",
                    method, pathWithQuery, status, durationMs);
        }
    }

    private boolean isLowValueOperationalEndpoint(String path) {
        return "/actuator/health".equals(path) || "/actuator/prometheus".equals(path);
    }

    private String sanitizedPath(String path, String query) {
        if (query == null || query.isBlank()) {
            return path;
        }
        if (SENSITIVE_QUERY_PARAMETER.matcher(query).find()) {
            return path + "?<redacted>";
        }
        return path + "?" + query;
    }
}
