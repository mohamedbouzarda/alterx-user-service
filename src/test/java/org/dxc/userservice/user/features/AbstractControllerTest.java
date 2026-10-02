package org.dxc.userservice.user.features;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.config.SecurityConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Base class shared by all MockMvc controller tests.
 *
 * <h3>Design choices</h3>
 * <ul>
 *   <li>{@code @WebMvcTest} — loads only the web slice (controller under test,
 *       all {@code @ControllerAdvice}, security filters). No JPA, no Kafka,
 *       no Feign clients. Handlers are {@code @MockitoBean}. Fast and focused.</li>
 *   <li>{@code @Import(SecurityConfig.class)} — brings in the production
 *       {@link SecurityConfig} so that {@code @RolesAllowed} enforcement and the
 *       JWT resource-server filter are active, giving realistic 401/403 behaviour.</li>
 *   <li>{@code @MockitoBean JwtDecoder} — prevents startup failure: Spring Boot
 *       tries to contact the Keycloak JWKS endpoint to build a real decoder;
 *       this mock short-circuits that without changing any security logic.</li>
 *   <li>{@code jwt()} post-processor — injects a pre-built
 *       {@code JwtAuthenticationToken} directly into the security context,
 *       bypassing the decoder. Authorities are set explicitly so the custom
 *       {@code realm_access.roles} converter is not needed in tests.</li>
 * </ul>
 */
@Import(SecurityConfig.class)
public abstract class AbstractControllerTest {

    // ── Fixed admin identity used across all happy-path tests ────────────────

    protected static final UUID ADMIN_UUID =
            UUID.fromString("aaaaaaaa-0000-0000-0000-aaaaaaaaaaaa");

    // ── Spring MVC & serialization ────────────────────────────────────────────

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    // ── Security — prevents "could not find JwkSet" at startup ───────────────

    @MockitoBean
    @SuppressWarnings("unused")
    private JwtDecoder jwtDecoder;

    /**
     * Prevents "JPA metamodel must not be empty" at startup.
     *
     * <p>{@code @EnableJpaAuditing} on {@link org.dxc.userservice.UserServiceApplication}
     * causes Spring to request a {@code JpaMetamodelMappingContext} bean, which
     * {@code @WebMvcTest} cannot provide (it loads no JPA infrastructure).
     * Mocking it here satisfies the dependency without touching production code.
     */
    @MockitoBean
    @SuppressWarnings("unused")
    private JpaMetamodelMappingContext jpaMetamodelMappingContext;

    // ── JWT helpers ───────────────────────────────────────────────────────────

    /**
     * Returns a JWT post-processor whose principal has the {@code ADMIN} role
     * and a fixed subject UUID. Use this for all happy-path and 404/409/422 tests.
     */
    protected static JwtRequestPostProcessor adminJwt() {
        return jwt()
                .jwt(b -> b
                        .subject(ADMIN_UUID.toString())
                        .claim("realm_access", Map.of("roles", List.of("ADMIN"))))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    /**
     * Returns a JWT post-processor for an authenticated user who does NOT hold
     * the {@code ADMIN} role. Use this for 403 Forbidden tests — except on
     * endpoints (like {@code FilterUsers}) that also allow {@code CHANGE_LEAD};
     * use {@link #teamLeadJwt()} there instead, since this fixture's role would
     * legitimately be granted access.
     */
    protected static JwtRequestPostProcessor nonAdminJwt() {
        return jwt()
                .jwt(b -> b
                        .subject(UUID.randomUUID().toString())
                        .claim("realm_access", Map.of("roles", List.of("CHANGE_LEAD"))))
                .authorities(new SimpleGrantedAuthority("ROLE_CHANGE_LEAD"));
    }

    /**
     * Same shape as {@link #nonAdminJwt()} — kept as a distinct, clearly-named
     * fixture for tests that exercise the CHANGE_LEAD role on purpose (e.g.
     * asserting it's granted access), rather than "any non-admin".
     */
    protected static JwtRequestPostProcessor changeLeadJwt() {
        return nonAdminJwt();
    }

    /**
     * Returns a JWT post-processor for an authenticated user holding only the
     * {@code TEAM_LEAD} role — neither ADMIN nor CHANGE_LEAD. Use this for 403
     * Forbidden tests on endpoints that allow more than one role, where
     * {@link #nonAdminJwt()}'s CHANGE_LEAD role would otherwise be granted access.
     */
    protected static JwtRequestPostProcessor teamLeadJwt() {
        return jwt()
                .jwt(b -> b
                        .subject(UUID.randomUUID().toString())
                        .claim("realm_access", Map.of("roles", List.of("TEAM_LEAD"))))
                .authorities(new SimpleGrantedAuthority("ROLE_TEAM_LEAD"));
    }

    /**
     * Returns a JWT post-processor simulating a service-to-service
     * client_credentials token whose service-account holds the
     * {@code USER_SERVICE_INTERNAL_CALLER} realm role (e.g. org-service
     * calling this internal endpoint). Authorization for internal endpoints
     * uses the same realm-role mechanism as user-facing endpoints — never an
     * OAuth scope.
     */
    protected static JwtRequestPostProcessor userServiceInternalCallerJwt() {
        return jwt()
                .jwt(b -> b
                        .subject("org-service")
                        .claim("realm_access", Map.of("roles", List.of("USER_SERVICE_INTERNAL_CALLER"))))
                .authorities(new SimpleGrantedAuthority("ROLE_USER_SERVICE_INTERNAL_CALLER"));
    }

    /**
     * Returns a JWT post-processor simulating a service-to-service token that
     * lacks the {@code USER_SERVICE_INTERNAL_CALLER} role. Use this for 403
     * tests on internal endpoints.
     */
    protected static JwtRequestPostProcessor missingInternalCallerRoleJwt() {
        return jwt()
                .jwt(b -> b
                        .subject("some-other-service")
                        .claim("realm_access", Map.of("roles", List.of("ORG_SERVICE_INTERNAL_CALLER"))))
                .authorities(new SimpleGrantedAuthority("ROLE_ORG_SERVICE_INTERNAL_CALLER"));
    }
}
