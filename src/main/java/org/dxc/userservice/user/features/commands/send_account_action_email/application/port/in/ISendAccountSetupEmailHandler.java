package org.dxc.userservice.user.features.commands.send_account_action_email.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IEventDrivenHandler;
import org.dxc.userservice.user.features.commands.send_account_action_email.application.SendAccountSetupEmailCommand;

public interface ISendAccountSetupEmailHandler extends IEventDrivenHandler<SendAccountSetupEmailCommand> {
    @Override
    void handle(SendAccountSetupEmailCommand command);
}
