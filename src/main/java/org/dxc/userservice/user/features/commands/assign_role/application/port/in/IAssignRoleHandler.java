package org.dxc.userservice.user.features.commands.assign_role.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.assign_role.application.AssignRoleCommand;

/**
 * Input port for the AssignRole use case.
 */
public interface IAssignRoleHandler extends IVoidCommandHandler<AssignRoleCommand> {
}