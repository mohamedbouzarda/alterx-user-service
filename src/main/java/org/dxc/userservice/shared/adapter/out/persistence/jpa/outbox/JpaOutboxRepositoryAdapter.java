package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import org.dxc.userservice.shared.application.ports.out.IOutboxRepository;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Infrastructure adapter implementing {@link IOutboxRepository}.
 *
 * <p>Translates between the application-layer {@link OutboxEvent} record
 * and the JPA {@link OutboxJpaEntity}. No domain knowledge here — pure
 * infrastructure plumbing.
 *
 * <p>{@code save()} is called inside the same transaction as the business
 * operation — this atomicity is the core guarantee of the Outbox Pattern.
 * If the business operation rolls back, the outbox row rolls back too.
 */
@Repository
public class JpaOutboxRepositoryAdapter implements IOutboxRepository {

    private final IJpaOutboxRepository jpaRepository;

    public JpaOutboxRepositoryAdapter(IJpaOutboxRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public void save(OutboxEvent event) {
        jpaRepository.save(OutboxJpaEntity.builder()
                .id(event.id())
                .eventType(event.eventType())
                .topic(event.topic())
                .aggregateId(event.aggregateId().toString())
                .payload(event.payload())
                .occurredOn(event.occurredOn())
                .published(false)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> findUnpublished(int limit) {
        return jpaRepository.findUnpublished(limit)
                .stream()
                .map(e -> new OutboxEvent(
                        e.getId(),
                        e.getEventType(),
                        e.getTopic(),
                        e.getAggregateId(),
                        e.getPayload(),
                        e.getOccurredOn()))
                .toList();
    }

    @Override
    @Transactional
    public void markPublished(UUID eventId) {
        jpaRepository.markPublished(eventId, Instant.now());
    }
}