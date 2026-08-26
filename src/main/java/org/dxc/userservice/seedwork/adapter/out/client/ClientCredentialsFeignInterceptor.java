package org.dxc.userservice.seedwork.adapter.out.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Component;

/**
 * Attaches a service-identity access token (OAuth2 client_credentials) to every
 * outbound Feign call made by user-service.
 *
 * <p>This replaces propagating the calling user's JWT: the user's roles have
 * no bearing on whether user-service is allowed to read org-service's
 * internal team data — that decision belongs to user-service's own service
 * identity and the {@code ORG_SERVICE_INTERNAL_CALLER} realm role granted to
 * its service-account. The {@code org-service-access} scope only shapes the
 * token's audience; it carries no authorization meaning.
 *
 * <p>The token is fetched (and cached/refreshed) via the
 * {@code user-service} client registration — see {@code application.yml}
 * under {@code spring.security.oauth2.client.registration.user-service}.
 */
@Component
public class ClientCredentialsFeignInterceptor implements RequestInterceptor {

    private static final String REGISTRATION_ID = "user-service";

    private final OAuth2AuthorizedClientManager authorizedClientManager;

    public ClientCredentialsFeignInterceptor(OAuth2AuthorizedClientManager authorizedClientManager) {
        this.authorizedClientManager = authorizedClientManager;
    }

    @Override
    public void apply(RequestTemplate template) {
        OAuth2AuthorizeRequest request = OAuth2AuthorizeRequest
                .withClientRegistrationId(REGISTRATION_ID)
                .principal(REGISTRATION_ID)
                .build();

        OAuth2AuthorizedClient authorizedClient = authorizedClientManager.authorize(request);
        if (authorizedClient == null) {
            throw new IllegalStateException(
                    "Unable to obtain a client_credentials access token for registration '" + REGISTRATION_ID + "'");
        }

        template.header("Authorization", "Bearer " + authorizedClient.getAccessToken().getTokenValue());
    }
}
