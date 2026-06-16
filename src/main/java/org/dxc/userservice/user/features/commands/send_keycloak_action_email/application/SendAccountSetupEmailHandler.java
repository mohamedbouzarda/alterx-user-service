package org.dxc.userservice.user.features.commands.send_keycloak_action_email.application;

import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.port.in.ISendAccountSetupEmailHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the SendKeycloakActionEmail use case.
 *
 * <p>Handles two triggers via {@code UserLifecycleKafkaConsumer}:
 * <ul>
 *   <li>{@code UserCreatedEvent} — sends VERIFY_EMAIL + UPDATE_PASSWORD link to a new user</li>
 *   <li>{@code PasswordResetRequestedEvent} — sends UPDATE_PASSWORD link to an existing user.
 *       If the user's email happens to be unverified, Keycloak will request verification first,
 *       then proceed to password setup. If already verified, Keycloak skips straight to
 *       the password form.</li>
 * </ul>
 *
 * <p>No Spring annotations — registered as a bean by {@code ApplicationLayerScannerConfig}
 * and wrapped in a transaction by {@code TransactionalDecoratorProcessor}.
 */
public class SendAccountSetupEmailHandler implements ISendAccountSetupEmailHandler {

    private static final Logger log = LoggerFactory.getLogger(SendAccountSetupEmailHandler.class);

    private final IIdentityProviderPort identityProviderPort;

    public SendAccountSetupEmailHandler(IIdentityProviderPort identityProviderPort) {
        this.identityProviderPort = identityProviderPort;
    }

    @Override
    public void handle(SendAccountSetupEmailCommand command) {
        log.info("Sending Keycloak action email for externalAuthId [{}]", command.externalAuthId().value());
        identityProviderPort.sendAccountSetupEmail(command.externalAuthId());
    }
}
