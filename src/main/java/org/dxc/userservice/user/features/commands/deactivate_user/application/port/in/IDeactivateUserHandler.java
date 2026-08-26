package org.dxc.userservice.user.features.commands.deactivate_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.deactivate_user.application.DeactivateUserCommand;

/**
 * Input port for the DeactivateUser use case.
 */
public interface IDeactivateUserHandler extends IVoidCommandHandler<DeactivateUserCommand> {
}