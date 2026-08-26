package org.dxc.userservice.user.features.commands.activate_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.activate_user.application.ActivateUserCommand;

/**
 * Input port for the ActivateUser use case.
 */
public interface IActivateUserHandler extends IVoidCommandHandler<ActivateUserCommand> {
}