package org.dxc.userservice.user.adapter.out.messaging.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.application.ports.out.IOutboxRepository;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.user.adapter.out.messaging.integration.mapper.DomainEventToIntegrationEventMapper;
import org.dxc.userservice.user.domain.events.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Infrastructure implementation of {@link IEventPublisher}.
 *
 * <p>Called by command handlers after every successful business operation:
 * <pre>
 *   userRepository.save(user);
 *   eventPublisher.publishAll(user.pullDomainEvents());
 * </pre>
 *
 * <p>For each domain event:
 * <ol>
 *   <li>Maps it to the corresponding Integration Event (primitives only)</li>
 *   <li>Serializes it to JSON via Jackson</li>
 *   <li>Writes an {@link OutboxEvent} row to the DB via {@link IOutboxRepository}</li>
 * </ol>
 *
 * <p>All of this happens inside the same transaction as the business operation
 * (managed by {@code TransactionalDecoratorProcessor}). If the transaction
 * rolls back, the outbox row rolls back too — no phantom events.
 *
 * <p>The actual Kafka send is done later by {@link KafkaOutboxPublisher} (scheduled).
 */
@Component
public class OutboxEventPublisher implements IEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventPublisher.class);

    private final IOutboxRepository outboxRepository;
    private final DomainEventToIntegrationEventMapper mapper;
    private final ObjectMapper objectMapper;

    public OutboxEventPublisher(IOutboxRepository outboxRepository,
                                DomainEventToIntegrationEventMapper mapper,
                                ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishAll(List<IDomainEvent> events) {
        events.forEach(this::publish);
    }

    private void publish(IDomainEvent event) {
        try {
            Object integrationEvent = toIntegrationEvent(event);
            if (integrationEvent == null) {
                log.warn("No integration event mapping found for domain event: {}",
                        event.getClass().getSimpleName());
                return;
            }

            String payload = objectMapper.writeValueAsString(integrationEvent);

            outboxRepository.save(new OutboxEvent(
                    event.getEventId(),
                    integrationEvent.getClass().getSimpleName(),
                    event.getAggregateRootId(),
                    payload,
                    event.getOccurredOn()
            ));

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to serialize integration event for: "
                            + event.getClass().getSimpleName(), e);
        }
    }

    /**
     * Routes each domain event to its corresponding mapper method.
     * Returns {@code null} for unknown event types (logged as warning).
     */
    private Object toIntegrationEvent(IDomainEvent event) {
        return switch (event) {
            case UserCreatedEvent e              -> mapper.toIntegration(e);
            case UserUpdatedEvent e              -> mapper.toIntegration(e);
            case UserActivatedEvent e            -> mapper.toIntegration(e);
            case UserDeactivatedEvent e          -> mapper.toIntegration(e);
            case UserDeletedEvent e              -> mapper.toIntegration(e);
            case RoleAssignedEvent e             -> mapper.toIntegration(e);
            case RoleRevokedEvent e              -> mapper.toIntegration(e);
            case PasswordResetRequestedEvent e   -> mapper.toIntegration(e);
            default                              -> null;
        };
    }
}