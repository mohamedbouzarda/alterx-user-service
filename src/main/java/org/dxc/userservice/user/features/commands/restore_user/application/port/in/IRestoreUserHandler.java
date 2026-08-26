package org.dxc.userservice.user.features.commands.restore_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.restore_user.application.RestoreUserCommand;

public interface IRestoreUserHandler extends IVoidCommandHandler<RestoreUserCommand> {
}
