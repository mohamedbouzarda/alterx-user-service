package org.dxc.userservice.user.adapter.out.identity;

import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures the Keycloak Admin Client bean.
 *
 * <p>All values are injected from environment variables — never hardcoded.
 * In Docker, these are set in {@code docker-compose.yml} under the
 * user-service service's {@code environment} section.
 *
 * <p>Required environment variables:
 * <pre>
 *   KEYCLOAK_BASE_URL           → e.g. http://keycloak:8080
 *   KEYCLOAK_REALM              → e.g. singularity
 *   KEYCLOAK_ADMIN_CLIENT_ID    → e.g. user-service-admin
 *   KEYCLOAK_ADMIN_CLIENT_SECRET → the client secret from Keycloak console
 * </pre>
 *
 * <p>The {@link Keycloak} client is a singleton — it manages its own
 * token lifecycle (auto-refresh before expiry). Do not create multiple
 * instances in the same application context.
 */
@Configuration
class KeycloakAdminConfig {

    @Value("${keycloak.base-url}")
    private String baseUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.user-service-client.id}")
    private String clientId;

    @Value("${keycloak.user-service-client.secret}")
    private String clientSecret;

    @Bean
    Keycloak keycloakAdminClient() {
        return KeycloakBuilder.builder()
                .serverUrl(baseUrl)
                .realm(realm)
                .clientId(clientId)
                .clientSecret(clientSecret)
                .grantType("client_credentials")
                .build();
    }

    String getRealm() {
        return realm;
    }
}