package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Spring Data repository for the {@code outbox_events} table.
 * Used exclusively by {@link JpaOutboxRepositoryAdapter}.
 */
public interface IJpaOutboxRepository extends JpaRepository<OutboxJpaEntity, UUID> {

    /**
     * Returns unpublished events ordered by occurrence time (oldest first).
     * The LIMIT is enforced by Spring Data via {@code Pageable} — we use a
     * raw query here for simplicity since batch size is small and controlled.
     */
    @Query("""
            SELECT o FROM OutboxJpaEntity o
            WHERE o.published = false
            ORDER BY o.occurredOn ASC
            LIMIT :limit
            """)
    List<OutboxJpaEntity> findUnpublished(@Param("limit") int limit);

    /**
     * Marks a single event as published in one UPDATE statement.
     * Called by {@code KafkaOutboxPublisher} after a successful Kafka send.
     */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE OutboxJpaEntity o
            SET o.published = true, o.publishedAt = :publishedAt
            WHERE o.id = :id
            """)
    void markPublished(@Param("id") UUID id, @Param("publishedAt") Instant publishedAt);
}