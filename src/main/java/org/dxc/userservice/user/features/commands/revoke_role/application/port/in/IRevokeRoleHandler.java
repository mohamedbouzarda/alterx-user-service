package org.dxc.userservice.user.features.commands.revoke_role.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.revoke_role.application.RevokeRoleCommand;

/**
 * Input port for the RevokeRole use case.
 */
public interface IRevokeRoleHandler extends IVoidCommandHandler<RevokeRoleCommand> {
}