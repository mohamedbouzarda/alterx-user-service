package org.dxc.userservice.outbox.adapter.out.persistence.jpa.repository;

import org.dxc.userservice.outbox.adapter.out.persistence.jpa.entities.OutboxEventJpaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface IOutboxJpaRepository extends JpaRepository<OutboxEventJpaEntity, UUID> {
    @Query("SELECT e FROM OutboxEventJpaEntity e WHERE e.published = false ORDER BY e.occurredOn ASC")
    List<OutboxEventJpaEntity> findUnpublished(Pageable pageable);
}
