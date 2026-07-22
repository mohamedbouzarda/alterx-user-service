package org.dxc.userservice.shared.adapter.out.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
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

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private static final String[] PUBLIC_ENDPOINTS = {
            "/actuator/health",
            "/actuator/info",
            "/actuator/prometheus",
            "/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    };

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    /**
     * The audience this service expects on every incoming token — see
     * {@code security.expected-audience} in application.yml. A token whose
     * {@code aud} claim does not contain this value is rejected, even if its
     * signature and issuer are valid. This prevents a token minted for one
     * microservice (e.g. org-service) from being replayed against another.
     */
    @Value("${security.expected-audience}")
    private String expectedAudience;

    /**
     * Overrides Spring Boot's auto-configured {@link JwtDecoder} to add
     * audience validation on top of the default issuer/signature/expiry
     * checks. Without this, any valid token issued by this Keycloak realm —
     * regardless of which client/service it was minted for — would be
     * accepted here.
     */
    @Bean
    public JwtDecoder jwtDecoder() {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuerUri).build();

        OAuth2TokenValidator<org.springframework.security.oauth2.jwt.Jwt> withAudience =
                new DelegatingOAuth2TokenValidator<>(
                        JwtValidators.createDefaultWithIssuer(issuerUri),
                        new JwtClaimValidator<List<String>>("aud",
                                aud -> aud != null && aud.contains(expectedAudience)));

        decoder.setJwtValidator(withAudience);
        return decoder;
    }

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
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(authenticationEntryPoint()))
                .build();
    }

    /**
     * Wraps Spring's default {@link BearerTokenAuthenticationEntryPoint} to log
     * every rejected/missing-token request (401) before delegating to the
     * unchanged default response — no client-visible behavior change, just
     * visibility into authentication failures for monitoring/detection.
     */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        AuthenticationEntryPoint delegate = new BearerTokenAuthenticationEntryPoint();
        return (request, response, authException) -> {
            log.warn("Authentication failed (401): {} {} — {}",
                    request.getMethod(), request.getRequestURI(), authException.getMessage());
            delegate.commence(request, response, authException);
        };
    }

    /**
     * Converts JWT claims to Spring Security authorities.
     *
     * <p>Two independent sources are combined into one authority set:
     * <ul>
     *   <li><b>Business roles</b> — read from {@code realm_access.roles} on
     *       end-user tokens, prefixed {@code ROLE_} (used by
     *       {@code @RolesAllowed}). Absent on service tokens.</li>
     *   <li><b>Technical scopes</b> — read from the standard OAuth2
     *       {@code scope} claim on client_credentials (service) tokens,
     *       prefixed {@code SCOPE_} by Spring's built-in
     *       {@link JwtGrantedAuthoritiesConverter} (used by
     *       {@code @PreAuthorize("hasAuthority('SCOPE_...')")}). Absent on
     *       end-user tokens.</li>
     * </ul>
     * A given endpoint is expected to check exactly one of the two —
     * business endpoints check {@code ROLE_*}, internal/service endpoints
     * check {@code SCOPE_*} — so there is no overlap risk in practice.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>(scopeConverter.convert(jwt));

            Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
            if (realmAccess != null && realmAccess.containsKey("roles")) {
                @SuppressWarnings("unchecked")
                Collection<String> roles = (Collection<String>) realmAccess.get("roles");
                roles.forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
            }

            return authorities;
        });
        return converter;
    }
}