package org.dxc.userservice.user.features.commands.update_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.update_user.application.UpdateUserCommand;

/**
 * Input port for the UpdateUser use case.
 * Extends {@link IVoidCommandHandler} — no return value needed.
 */
public interface IUpdateUserHandler extends IVoidCommandHandler<UpdateUserCommand> {
}