package org.dxc.userservice.user.features.commands.reset_password.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.reset_password.application.ResetPasswordCommand;

/**
 * Input port for the ResetPassword use case.
 */
public interface IResetPasswordHandler extends IVoidCommandHandler<ResetPasswordCommand> {
}