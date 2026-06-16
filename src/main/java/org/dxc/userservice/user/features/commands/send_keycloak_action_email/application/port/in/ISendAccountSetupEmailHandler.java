package org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.SendAccountSetupEmailCommand;

public interface ISendAccountSetupEmailHandler extends IVoidCommandHandler<SendAccountSetupEmailCommand> {
    @Override
    void handle(SendAccountSetupEmailCommand command);
}
