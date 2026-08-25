package org.dxc.userservice.outbox.adapter.out.persistence.jpa;

import org.dxc.userservice.outbox.adapter.out.persistence.jpa.entities.OutboxEventJpaEntity;
import org.dxc.userservice.outbox.adapter.out.persistence.jpa.mapper.OutboxEventMapper;
import org.dxc.userservice.outbox.adapter.out.persistence.jpa.repository.IOutboxJpaRepository;
import org.dxc.userservice.outbox.domain.repository.IOutboxEventRepository;
import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
@Repository
@Transactional
public class OutboxEventJpaRepositoryAdapter implements IOutboxEventRepository {

    private final IOutboxJpaRepository jpaRepository;

    public OutboxEventJpaRepositoryAdapter(IOutboxJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OutboxEvent> findById(UUID eventId) {
        return jpaRepository.findById(eventId).map(OutboxEventMapper::toDomain);
    }

    @Override
    public OutboxEvent save(OutboxEvent outboxEvent) {
        // 1. Check if the entity already exists in the database
        Optional<OutboxEventJpaEntity> existingEntityOpt = jpaRepository.findById(outboxEvent.getId());
        OutboxEventJpaEntity saved;
        if (existingEntityOpt.isPresent()) {
            // Update the managed entity when the aggregate already exists.
            OutboxEventJpaEntity existingEntity = existingEntityOpt.get();

            // Overwrite the fields in memory using our new mapper method
            OutboxEventMapper.updateJpaEntity(outboxEvent, existingEntity);

            // Save it. Hibernate sees the existing @Version and issues an UPDATE.
            saved = jpaRepository.save(existingEntity);
        } else {
            // Map a new persistence entity for a new aggregate.
            OutboxEventJpaEntity newEntity = OutboxEventMapper.toJpa(outboxEvent);

            // Save it. Hibernate sees @Version is null and issues an INSERT.
            saved = jpaRepository.save(newEntity);
        }
        return OutboxEventMapper.toDomain(saved);
    }
}
