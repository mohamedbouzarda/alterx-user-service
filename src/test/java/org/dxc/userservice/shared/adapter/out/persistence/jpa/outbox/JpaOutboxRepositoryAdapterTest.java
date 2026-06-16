package org.dxc.userservice.shared.adapter.out.persistence.jpa.outbox;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.AbstractJpaIntegrationTest;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import({JpaOutboxRepositoryAdapter.class})
@DisplayName("JpaOutboxRepositoryAdapter")
class JpaOutboxRepositoryAdapterTest extends AbstractJpaIntegrationTest {

    @Autowired
    private JpaOutboxRepositoryAdapter sut;

    @Autowired
    private IJpaOutboxRepository jpaRepository;

    private OutboxEvent buildEvent(String eventType, Instant occurredOn) {
        return new OutboxEvent(
                UUID.randomUUID(),
                eventType,
                "user-events-test",
                UUID.randomUUID(),
                "{\"key\":\"value\"}",
                occurredOn
        );
    }

    // =========================================================================
    // save
    // =========================================================================

    @Test
    @DisplayName("should persist the outbox event as unpublished")
    void should_persist_outbox_event_as_unpublished() {
        OutboxEvent event = buildEvent("UserCreatedIntegrationEvent", Instant.now());

        sut.save(event);

        List<OutboxJpaEntity> all = jpaRepository.findAll();
        assertThat(all).hasSize(1);
        OutboxJpaEntity saved = all.get(0);
        assertThat(saved.getId()).isEqualTo(event.id());
        assertThat(saved.getEventType()).isEqualTo("UserCreatedIntegrationEvent");
        assertThat(saved.isPublished()).isFalse();
    }

    @Test
    @DisplayName("should store the payload and aggregateId correctly")
    void should_store_payload_and_aggregate_id_correctly() {
        UUID aggregateId = UUID.randomUUID();
        OutboxEvent event = new OutboxEvent(
                UUID.randomUUID(),
                "UserActivatedIntegrationEvent",
                "user-events-test",
                aggregateId,
                "{\"userId\":\"" + aggregateId + "\"}",
                Instant.now()
        );

        sut.save(event);

        OutboxJpaEntity saved = jpaRepository.findAll().get(0);
        assertThat(saved.getAggregateId()).isEqualTo(aggregateId.toString());
        assertThat(saved.getPayload()).contains(aggregateId.toString());
    }

    // =========================================================================
    // findUnpublished
    // =========================================================================

    @Test
    @DisplayName("should return unpublished events ordered by occurredOn ascending")
    void should_return_unpublished_events_ordered_by_occurred_on_ascending() {
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        sut.save(buildEvent("EventC", base.plusSeconds(20)));
        sut.save(buildEvent("EventA", base));
        sut.save(buildEvent("EventB", base.plusSeconds(10)));

        List<OutboxEvent> result = sut.findUnpublished(10);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).eventType()).isEqualTo("EventA");
        assertThat(result.get(1).eventType()).isEqualTo("EventB");
        assertThat(result.get(2).eventType()).isEqualTo("EventC");
    }

    @Test
    @DisplayName("should not return already published events")
    void should_not_return_already_published_events() {
        OutboxEvent published   = buildEvent("PublishedEvent",   Instant.now());
        OutboxEvent unpublished = buildEvent("UnpublishedEvent", Instant.now().plusSeconds(1));
        sut.save(published);
        sut.save(unpublished);
        sut.markPublished(published.id());

        List<OutboxEvent> result = sut.findUnpublished(10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).eventType()).isEqualTo("UnpublishedEvent");
    }

    @Test
    @DisplayName("should respect the limit parameter")
    void should_respect_the_limit_parameter() {
        sut.save(buildEvent("Event1", Instant.now()));
        sut.save(buildEvent("Event2", Instant.now().plusSeconds(1)));
        sut.save(buildEvent("Event3", Instant.now().plusSeconds(2)));

        List<OutboxEvent> result = sut.findUnpublished(2);

        assertThat(result).hasSize(2);
    }

    @Test
    @DisplayName("should return empty list when all events are published")
    void should_return_empty_list_when_all_events_are_published() {
        OutboxEvent event = buildEvent("SomeEvent", Instant.now());
        sut.save(event);
        sut.markPublished(event.id());

        assertThat(sut.findUnpublished(10)).isEmpty();
    }

    // =========================================================================
    // markPublished
    // =========================================================================

    @Test
    @DisplayName("should set published=true on the target event")
    void should_set_published_true_on_target_event() {
        OutboxEvent event = buildEvent("UserDeletedIntegrationEvent", Instant.now());
        sut.save(event);

        sut.markPublished(event.id());

        OutboxJpaEntity entity = jpaRepository.findById(event.id()).orElseThrow();
        assertThat(entity.isPublished()).isTrue();
    }

    @Test
    @DisplayName("should set publishedAt to a non-null timestamp")
    void should_set_published_at_timestamp() {
        OutboxEvent event = buildEvent("RoleAssignedIntegrationEvent", Instant.now());
        sut.save(event);

        sut.markPublished(event.id());

        OutboxJpaEntity entity = jpaRepository.findById(event.id()).orElseThrow();
        assertThat(entity.getPublishedAt()).isNotNull();
    }

    @Test
    @DisplayName("should not affect other unpublished events when marking one as published")
    void should_not_affect_other_events_when_marking_one_as_published() {
        OutboxEvent target = buildEvent("TargetEvent", Instant.now());
        OutboxEvent other  = buildEvent("OtherEvent",  Instant.now().plusSeconds(1));
        sut.save(target);
        sut.save(other);

        sut.markPublished(target.id());

        List<OutboxEvent> unpublished = sut.findUnpublished(10);
        assertThat(unpublished).hasSize(1);
        assertThat(unpublished.get(0).eventType()).isEqualTo("OtherEvent");
    }
}