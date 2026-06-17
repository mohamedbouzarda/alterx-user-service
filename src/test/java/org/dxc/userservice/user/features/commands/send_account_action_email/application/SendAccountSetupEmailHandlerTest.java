package org.dxc.userservice.user.features.commands.send_account_action_email.application;

import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@DisplayName("SendAccountSetupEmailHandler")
class SendAccountSetupEmailHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IIdentityProviderPort        identityProviderPort;
    private SendAccountSetupEmailHandler sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final ExternalAuthId EXTERNAL_AUTH_ID =
            ExternalAuthId.of(UUID.randomUUID().toString());

    @BeforeEach
    void setUp() {
        identityProviderPort = mock(IIdentityProviderPort.class);
        sut = new SendAccountSetupEmailHandler(identityProviderPort);
    }

    // =========================================================================
    // Happy path
    // =========================================================================

    @Nested
    @DisplayName("When handling a SendAccountSetupEmailCommand")
    class WhenHandlingCommand {

        @Test
        @DisplayName("should call sendAccountSetupEmail on the identity provider with the command's ExternalAuthId")
        void should_call_sendAccountSetupEmail_with_command_external_auth_id() {
            sut.handle(new SendAccountSetupEmailCommand(EXTERNAL_AUTH_ID));

            verify(identityProviderPort).sendAccountSetupEmail(EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should call the identity provider exactly once — no retries, no duplicate sends")
        void should_call_identity_provider_exactly_once() {
            sut.handle(new SendAccountSetupEmailCommand(EXTERNAL_AUTH_ID));

            verify(identityProviderPort, times(1)).sendAccountSetupEmail(any());
        }
    }
}
