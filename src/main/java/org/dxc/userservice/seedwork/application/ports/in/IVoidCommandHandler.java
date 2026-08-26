package org.dxc.userservice.seedwork.application.ports.in;

/**
 * Input port for commands that return nothing (void).
 *
 * <p>Implemented by all command handlers that perform a state-changing
 * operation without returning a value — e.g. CreateUser, AssignRole,
 * DeactivateUser.
 *
 * <p>The {@code TransactionalDecoratorProcessor} wraps every bean implementing
 * this interface in a transactional proxy at startup. Handlers must NOT
 * declare {@code @Transactional} themselves.
 *
 * @param <C> the command type carried by this handler
 */
public interface IVoidCommandHandler<C> {
    void handle(C command);
}