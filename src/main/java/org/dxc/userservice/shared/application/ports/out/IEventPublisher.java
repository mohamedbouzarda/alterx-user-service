package org.dxc.userservice.shared.application.ports.out;

import org.dxc.userservice.shared.domain.events.IDomainEvent;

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
 * <p>The infrastructure implementation ({@code OutboxEventPublisher}) maps each
 * {@link IDomainEvent} to its corresponding Integration Event and writes it to
 * the {@code outbox_events} table inside the same DB transaction.
 * A separate scheduled job ({@code KafkaOutboxPublisher}) then picks up
 * unpublished rows and sends them to Kafka.
 *
 * <p>This port lives in the application layer — it has no Kafka dependency.
 * The domain remains completely decoupled from the message broker.
 */
public interface IEventPublisher {
    void publishAll(List<IDomainEvent> events);
}