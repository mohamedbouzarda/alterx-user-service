package org.dxc.userservice.user.features.commands.create_user.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IReturnCommandHandler;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;

import java.util.UUID;

/**
 * Input port for the CreateUser use case.
 * <p>Returns the newly created user's internal UUID so the controller
 * can build the Location header in the 201 Created response.
 *
 * <p>Extends {@link IReturnCommandHandler} — wrapped in a transactional
 * proxy by {@code TransactionalDecoratorProcessor} at startup.
 */
public interface ICreateUserHandler
        extends IReturnCommandHandler<UUID, CreateUserCommand> {
}