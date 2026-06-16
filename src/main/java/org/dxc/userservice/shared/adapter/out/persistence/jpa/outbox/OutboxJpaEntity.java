package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code outbox_events} table.
 *
 * <p>Does NOT extend {@link org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.BaseJpaEntity}
 * — outbox rows are never audited and have no created_by/updated_by semantics.
 * Their lifecycle is driven by the Outbox Pattern scheduler, not user actions.
 *
 * <p>{@code published} starts as {@code false} at INSERT time.
 * {@code KafkaOutboxPublisher} sets it to {@code true} after a successful Kafka send.
 */
@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "event_type", nullable = false, length = 255)
    private String eventType;

    @Column(name = "topic", nullable = false, length = 255)
    private String topic;

    @Column(name = "aggregate_id", nullable = false, length = 255)
    private String aggregateId;

    // JSON-serialized Integration Event payload
    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "occurred_on", nullable = false)
    private Instant occurredOn;

    @Column(name = "published", nullable = false)
    @Builder.Default
    private boolean published = false;

    @Column(name = "published_at")
    private Instant publishedAt;
}