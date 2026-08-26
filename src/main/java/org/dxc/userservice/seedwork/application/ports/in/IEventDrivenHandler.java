package org.dxc.userservice.seedwork.application.ports.in;

/**
 * Input port for handlers triggered by external events (e.g. Kafka messages).
 *
 * <p>Unlike {@link IVoidCommandHandler}, implementations are NOT wrapped in a
 * transactional proxy by {@code TransactionalDecoratorProcessor}. Use this interface
 * when the handler performs no DB writes and must not hold a connection open during
 * blocking I/O (e.g. Keycloak HTTP calls).
 *
 * @param <C> the command type carried by this handler
 */
public interface IEventDrivenHandler<C> {
    void handle(C command);
}
