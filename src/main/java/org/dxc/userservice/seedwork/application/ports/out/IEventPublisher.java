package org.dxc.userservice.seedwork.application.ports.out;

import org.dxc.userservice.seedwork.domain.events.IDomainEvent;

import java.util.List;

/**
 * Output port: dispatches domain events to the Outbox table.
 *
 * <p>The application layer (Handler) calls this after every successful command:
 * <pre>{@code
 *   userRepository.save(user);
 *   eventPublisher.publishAll(user.pullDomainEvents());
 * }</pre>
 *
 * <p>The annotation-driven outbox adapter maps each annotated domain event to
 * its corresponding integration event and writes it to the {@code outbox_events}
 * table inside the same DB transaction. The outbox relay later publishes the
 * persisted message to Kafka.
 *
 * <p>This port lives in the application layer — it has no Kafka dependency.
 * The domain remains completely decoupled from the message broker.
 */
public interface IEventPublisher {
    void publishAll(List<IDomainEvent> events);
}
