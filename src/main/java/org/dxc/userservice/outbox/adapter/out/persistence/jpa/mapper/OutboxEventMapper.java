package org.dxc.userservice.outbox.adapter.out.persistence.jpa.mapper;

import org.dxc.userservice.outbox.adapter.out.persistence.jpa.entities.OutboxEventJpaEntity;
import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.dxc.userservice.outbox.domain.valueobjects.AggregateId;
import org.dxc.userservice.outbox.domain.valueobjects.EventType;
import org.dxc.userservice.outbox.domain.valueobjects.OccurredOn;
import org.dxc.userservice.outbox.domain.valueobjects.Payload;

import java.util.UUID;

/**
 * Maps outbox event mapper data between layers.
 */
public final class OutboxEventMapper {

    private OutboxEventMapper() {
        /* utility / mapper class */
    }

    /**
     * Handles the update jpa entity request.
     *
     * @param domain domain model instance
     * @param existingJpa existing jpa
     */
    public static void updateJpaEntity(OutboxEvent domain, OutboxEventJpaEntity existingJpa) {
        existingJpa.setEventType(domain.getEventType().value());
        existingJpa.setAggregateId(UUID.fromString(domain.getAggregateId().value().toString()));
        existingJpa.setOccurredOn(domain.getOccurredOn().value());
        existingJpa.setPayload(domain.getPayload().value());
        existingJpa.setPublished(domain.isPublished());
        existingJpa.setPublishedAt(domain.getPublishedAt());
    }

    /**
     * Maps the domain model to the JPA representation.
     *
     * @param domain domain model instance
     * @return mapped target representation
     */
    public static OutboxEventJpaEntity toJpa(OutboxEvent domain) {
        return OutboxEventJpaEntity.builder()
                .id(domain.getId())
                .eventType(domain.getEventType().value())
                .aggregateId(UUID.fromString(domain.getAggregateId().value().toString()))
                .occurredOn(domain.getOccurredOn().value())
                .payload(domain.getPayload().value())
                .published(domain.isPublished())
                .publishedAt(domain.getPublishedAt())
                .build();
    }

    /**
     * Maps the persistence model back to the domain model.
     *
     * @param jpa persistence entity instance
     * @return mapped target representation
     */
    public static OutboxEvent toDomain(OutboxEventJpaEntity jpa) {
        return OutboxEvent.reconstitute(
                jpa.getId(),
                EventType.of(jpa.getEventType()),
                AggregateId.of(jpa.getAggregateId()),
                Payload.of(jpa.getPayload()),
                OccurredOn.of(jpa.getOccurredOn()),
                jpa.isPublished(),
                jpa.getPublishedAt()
        );
    }


}
