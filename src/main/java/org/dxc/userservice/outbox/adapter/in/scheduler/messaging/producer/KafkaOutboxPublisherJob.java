package org.dxc.userservice.outbox.adapter.in.scheduler.messaging.producer;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.kafka.clients.producer.ProducerRecord;

import org.dxc.userservice.shared.config.KafkaTopicProperties;
import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application.MarkOutboxEventPublishedCommand;
import org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application.port.in.IMarkOutboxEventPublishedHandler;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.GetUnpublishedEventsQuery;
import org.dxc.userservice.outbox.features.queries.get_unpublished_events.application.port.in.IGetUnpublishedEventsHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.nio.charset.StandardCharsets;
/**
 * Outbox relay job that reads unpublished rows from {@code outbox_events} and
 * sends them to Kafka.
 * <p>
 * In a scaled deployment, every pod runs the scheduled job. The
 * {@link SchedulerLock} annotation prevents multiple pods from publishing the
 * same outbox row in the same relay cycle.
 * <p>
 * {@code lockAtMostFor} is the crash-safety timeout for the lock.
 * {@code lockAtLeastFor} is the minimum hold time and prevents rapid
 * reacquisition by the same pod.
 * <p>
 * Topic names are externalized under
 * {@code app.kafka.topics.outbox-event-types}.
 */
@Component
@ConditionalOnProperty(
        prefix = "outbox.relay",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class KafkaOutboxPublisherJob {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxPublisherJob.class);
    private static final int BATCH_SIZE = 100;

    private final IMarkOutboxEventPublishedHandler markOutboxEventPublishedHandler;
    private final IGetUnpublishedEventsHandler getUnpublishedEventsHandler;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final KafkaTopicProperties topicProperties;

    public KafkaOutboxPublisherJob(IMarkOutboxEventPublishedHandler markOutboxEventPublishedHandler,
                                   IGetUnpublishedEventsHandler getUnpublishedEventsHandler,
                                   KafkaTemplate<String, String> kafkaTemplate,
                                   KafkaTopicProperties topicProperties) {
        this.getUnpublishedEventsHandler = getUnpublishedEventsHandler;
        this.markOutboxEventPublishedHandler = markOutboxEventPublishedHandler;
        this.kafkaTemplate = kafkaTemplate;
        this.topicProperties = topicProperties;
    }
    /**
     * Relays unpublished outbox events to Kafka.
     */
    @Scheduled(fixedDelayString = "${outbox.relay.delay-ms:5000}")
    @SchedulerLock(name = "KafkaOutboxPublisher",
            lockAtMostFor = "PT25S",
            lockAtLeastFor = "PT4S")
    /**
     * Relays unpublished outbox events to Kafka and marks successful sends as published.
     */
    @Transactional
    public void relay() {
        List<OutboxEvent> unpublished;
        try {
            unpublished = getUnpublishedEventsHandler.handle(new GetUnpublishedEventsQuery(BATCH_SIZE));
        } catch (Exception e) {
            log.error("KafkaOutboxPublisherJob: failed to query outbox — skipping cycle: {}",
                    e.getMessage(), e);
            return; // Do not let DB errors crash the scheduler thread
        }

        if (unpublished.isEmpty()) return;

        log.debug("KafkaOutboxPublisherJob: processing {} event(s)", unpublished.size());
        Instant batchStart = Instant.now();
        int published = 0;

        for (OutboxEvent event : unpublished) {
            try {
                String topic = topicProperties.topicForOutboxEventType(event.getEventType().value());

                ProducerRecord<String, String> record = new ProducerRecord<>(
                        topic,
                        event.getAggregateId().value().toString(),
                        event.getPayload().value());
                record.headers().add(
                        "eventType",
                        event.getEventType().value().getBytes(StandardCharsets.UTF_8));

                kafkaTemplate.send(record)
                        .get(); // synchronous — confirms delivery before marking published

                markOutboxEventPublishedHandler.handle(
                        new MarkOutboxEventPublishedCommand(event.getId())
                );
                published++;
                log.debug("Published [{}] for aggregateId={}", event.getEventType().value(), event.getAggregateId().value());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("KafkaOutboxPublisherJob: interrupted while publishing event id={} type={}. "
                                + "Stopping batch — {} of {} events published this cycle.",
                        event.getId(), event.getEventType().value(), published, unpublished.size(), e);
                return;
            } catch (Exception e) {
                // Stop processing the batch on first failure.
                // Ordered delivery per aggregate must be preserved.
                // This event will be retried on the next poll cycle.
                log.error("KafkaOutboxPublisherJob: failed to publish event id={} type={}: {}. "
                                + "Stopping batch — {} of {} events published this cycle.",
                        event.getId(), event.getEventType().value(), e.getMessage(),
                        published, unpublished.size());
                return;
            }
        }

        log.info("KafkaOutboxPublisherJob: published {} event(s) in {}ms",
                published, Duration.between(batchStart, Instant.now()).toMillis());
    }
}
