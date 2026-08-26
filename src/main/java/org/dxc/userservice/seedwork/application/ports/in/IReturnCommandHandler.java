package org.dxc.userservice.seedwork.application.ports.in;

/**
 * Input port for commands that return a value.
 *
 * <p>Implemented by command handlers that perform a state-changing operation
 * AND return a result to the caller — e.g. CreateUser returning the newly
 * created user's UUID.
 *
 * <p>Like {@link IVoidCommandHandler}, every bean implementing this interface
 * is wrapped in a transactional proxy by {@code TransactionalDecoratorProcessor}.
 * Handlers must NOT declare {@code @Transactional} themselves.
 *
 * @param <R> the return type
 * @param <C> the command type
 */
public interface IReturnCommandHandler<R, C> {
    R handle(C command);
}