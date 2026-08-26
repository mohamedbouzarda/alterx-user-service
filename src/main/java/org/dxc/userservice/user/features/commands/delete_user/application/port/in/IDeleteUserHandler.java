package org.dxc.userservice.user.features.commands.delete_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.delete_user.application.DeleteUserCommand;

/**
 * Input port for the DeleteUser use case.
 */
public interface IDeleteUserHandler extends IVoidCommandHandler<DeleteUserCommand> {
}