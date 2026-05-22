package org.dxc.userservice.shared.adapter.out.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Spring Security configuration for the User Service.
 *
 * <h3>JWT Resource Server</h3>
 * <p>Every request must carry a valid Bearer token issued by the identity
 * provider. Spring validates the token signature against the JWKS endpoint
 * discovered from {@code KEYCLOAK_ISSUER_URI} (configured in application.yml).
 *
 * <h3>Role extraction</h3>
 * <p>Roles are extracted from the {@code realm_access.roles} claim in the JWT.
 * Each role is prefixed with {@code ROLE_} so Spring Security's
 * {@code @RolesAllowed} works without additional configuration.
 * Example: Keycloak role {@code ADMIN} → authority {@code ROLE_ADMIN}.
 *
 * <h3>Session policy</h3>
 * <p>STATELESS — no session, no cookie. Every request is independently
 * authenticated via its JWT token. This is mandatory for microservices.
 *
 * <h3>Public endpoints</h3>
 * <p>Actuator health and Swagger UI are publicly accessible for monitoring
 * and documentation. All other endpoints require authentication.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(jsr250Enabled = true) // enables @RolesAllowed
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info",
            "/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    /**
     * Converts JWT claims to Spring Security authorities.
     *
     * <p>Reads the {@code realm_access.roles} claim from the Keycloak JWT
     * and maps each role to a {@link SimpleGrantedAuthority} with the
     * {@code ROLE_} prefix required by Spring Security's {@code @RolesAllowed}.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess == null || !realmAccess.containsKey("roles")) return List.of();

            @SuppressWarnings("unchecked")
            Collection<String> roles = (Collection<String>) realmAccess.get("roles");

            return roles.stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .map(a -> (org.springframework.security.core.GrantedAuthority) a)
                    .toList();
        });
        return converter;
    }
}