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
import org.springframework.beans.factory.annotation.Value;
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
 *   <li>Resolves the Integration Event payload AND its Kafka topic in one switch</li>
 *   <li>Serializes the payload to JSON via Jackson</li>
 *   <li>Writes an {@link OutboxEvent} row (including the topic) to the DB via
 *       {@link IOutboxRepository}</li>
 * </ol>
 *
 * <p>All of this happens inside the same transaction as the business operation.
 * If the transaction rolls back, the outbox row rolls back too — no phantom events.
 *
 * <p>The actual Kafka send is done later by {@link KafkaOutboxPublisher} (scheduled).
 * Storing the topic in the outbox row means {@code KafkaOutboxPublisher} needs no
 * event-type switch of its own — adding a new event type only requires updating the
 * {@link #mapEvent(IDomainEvent)} switch here.
 */
@Component
public class OutboxEventPublisher implements IEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventPublisher.class);

    private final IOutboxRepository outboxRepository;
    private final DomainEventToIntegrationEventMapper mapper;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.user-created}")
    private String userCreatedTopic;

    @Value("${kafka.topics.user-updated}")
    private String userUpdatedTopic;

    @Value("${kafka.topics.user-activated}")
    private String userActivatedTopic;

    @Value("${kafka.topics.user-deactivated}")
    private String userDeactivatedTopic;

    @Value("${kafka.topics.user-deleted}")
    private String userDeletedTopic;

    @Value("${kafka.topics.role-assigned}")
    private String roleAssignedTopic;

    @Value("${kafka.topics.role-revoked}")
    private String roleRevokedTopic;

    @Value("${kafka.topics.password-reset-requested}")
    private String passwordResetRequestedTopic;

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
        MappedEvent mapped = mapEvent(event);
        if (mapped == null) {
            log.warn("No mapping found for domain event: {}", event.getClass().getSimpleName());
            return;
        }

        try {
            String payload = objectMapper.writeValueAsString(mapped.payload());

            outboxRepository.save(new OutboxEvent(
                    event.getEventId(),
                    mapped.payload().getClass().getSimpleName(),
                    mapped.topic(),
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
     * Single source of truth for event routing: maps each domain event to its
     * integration event payload AND its Kafka topic. Adding a new event type
     * requires only one new case here — no other class needs updating.
     */
    private MappedEvent mapEvent(IDomainEvent event) {
        return switch (event) {
            case UserCreatedEvent e            -> new MappedEvent(mapper.toIntegration(e), userCreatedTopic);
            case UserUpdatedEvent e            -> new MappedEvent(mapper.toIntegration(e), userUpdatedTopic);
            case UserActivatedEvent e          -> new MappedEvent(mapper.toIntegration(e), userActivatedTopic);
            case UserDeactivatedEvent e        -> new MappedEvent(mapper.toIntegration(e), userDeactivatedTopic);
            case UserDeletedEvent e            -> new MappedEvent(mapper.toIntegration(e), userDeletedTopic);
            case RoleAssignedEvent e           -> new MappedEvent(mapper.toIntegration(e), roleAssignedTopic);
            case RoleRevokedEvent e            -> new MappedEvent(mapper.toIntegration(e), roleRevokedTopic);
            case PasswordResetRequestedEvent e -> new MappedEvent(mapper.toIntegration(e), passwordResetRequestedTopic);
            default                            -> null;
        };
    }

    private record MappedEvent(Object payload, String topic) {}
}
