package org.dxc.userservice.outbox.adapter.in.scheduler.messaging.producer;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.dxc.userservice.outbox.domain.valueobjects.AggregateId;
import org.dxc.userservice.outbox.domain.valueobjects.EventType;
import org.dxc.userservice.outbox.domain.valueobjects.OccurredOn;
import org.dxc.userservice.outbox.domain.valueobjects.Payload;
import org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application.MarkOutboxEventPublishedCommand;
import org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application.port.in.IMarkOutboxEventPublishedHandler;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.GetUnpublishedEventsQuery;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.port.in.IGetUnpublishedEventsHandler;
import org.dxc.userservice.shared.config.KafkaTopicProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("KafkaOutboxPublisherJob")
class KafkaOutboxPublisherJobTest {

    @Test
    @DisplayName("given a User event when relayed then publishes to the shared topic with its event type header")
    void given_user_event_when_relayed_then_publishes_to_shared_topic_with_event_type_header() {
        IMarkOutboxEventPublishedHandler markHandler = mock(IMarkOutboxEventPublishedHandler.class);
        IGetUnpublishedEventsHandler getHandler = mock(IGetUnpublishedEventsHandler.class);
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        KafkaOutboxPublisherJob job = new KafkaOutboxPublisherJob(markHandler, getHandler, kafkaTemplate, topicProperties());
        OutboxEvent event = event("USER_CREATED", UUID.randomUUID());
        when(getHandler.handle(any(GetUnpublishedEventsQuery.class))).thenReturn(List.of(event));
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(null));

        job.relay();

        ArgumentCaptor<ProducerRecord<String, String>> recordCaptor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(recordCaptor.capture());
        ProducerRecord<String, String> record = recordCaptor.getValue();
        assertThat(record.topic()).isEqualTo("user.notification-event.v1");
        assertThat(new String(record.headers().lastHeader("eventType").value(), StandardCharsets.UTF_8))
                .isEqualTo("USER_CREATED");
        verify(markHandler).handle(new MarkOutboxEventPublishedCommand(event.getId()));
    }

    private OutboxEvent event(String eventType, UUID aggregateId) {
        return OutboxEvent.create(
                UUID.randomUUID(),
                EventType.of(eventType),
                AggregateId.of(aggregateId),
                Payload.of("{\"event\":\"created\"}"),
                OccurredOn.of(Instant.parse("2026-08-25T00:00:00Z"))
        );
    }

    private KafkaTopicProperties topicProperties() {
        KafkaTopicProperties properties = new KafkaTopicProperties();
        properties.getOutboxEventTypes().put("USER_CREATED", "user.notification-event.v1");
        return properties;
    }
}
