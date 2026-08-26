package org.dxc.userservice.config;

import org.dxc.userservice.seedwork.adapter.out.persistence.jpa.entity.BaseJpaEntity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

/**
 * Provides the current auditor (user identity) to Spring Data JPA Auditing.
 *
 * <p>Populates the {@code created_by} and {@code updated_by} columns in
 * {@link BaseJpaEntity}
 * automatically on every INSERT and UPDATE.
 *
 * <p>The auditor is extracted from the JWT {@code sub} claim (the subject UUID
 * assigned by the identity provider). If no authentication is present
 * (e.g. during scheduled jobs or tests), {@code Optional.empty()} is returned
 * and the column is left null — which is acceptable for system-initiated operations.
 */
@Configuration
public class AuditorAwareConfig {

    @Bean
    public AuditorAware<String> auditorProvider() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) return Optional.empty();
            Object principal = auth.getPrincipal();
            if (principal instanceof Jwt jwt) return Optional.ofNullable(jwt.getSubject());
            return Optional.empty();
        };
    }
}