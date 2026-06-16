package org.dxc.userservice.user.adapter.out.messaging.producer;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.dxc.userservice.shared.application.ports.out.IOutboxRepository;
import org.dxc.userservice.shared.application.ports.out.OutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scheduled job — polls unpublished outbox rows and sends them to Kafka.
 *
 * <p>Runs every 5 seconds. ShedLock ensures only one instance runs at a time
 * in a multi-pod deployment — prevents duplicate Kafka messages when multiple
 * instances of the User Service are running simultaneously.
 *
 * <h3>At-least-once delivery</h3>
 * <p>If the Kafka send succeeds but {@code markPublished} fails (e.g. DB crash),
 * the event will be re-sent on the next run. Consumers must be idempotent and
 * deduplicate using the {@code eventId} UUID in the message key.
 *
 * <h3>Batch size</h3>
 * <p>Processes up to {@code outbox.batch-size} events per run (default: 50).
 * Keeps latency low and prevents memory pressure on large backlogs.
 *
 * <h3>No event-type switch</h3>
 * <p>The Kafka topic is stored in the outbox row by {@link OutboxEventPublisher}.
 * This class reads it directly — no event-type routing logic needed here.
 */
@Component
public class KafkaOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxPublisher.class);

    private final IOutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${outbox.batch-size:50}")
    private int batchSize;

    public KafkaOutboxPublisher(IOutboxRepository outboxRepository,
                                KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${outbox.polling-interval-ms:5000}")
    @SchedulerLock(name = "KafkaOutboxPublisher", lockAtMostFor = "30s", lockAtLeastFor = "5s")
    public void publishPendingEvents() {
        List<OutboxEvent> pending = outboxRepository.findUnpublished(batchSize);
        if (pending.isEmpty()) return;

        log.debug("Publishing {} outbox events to Kafka", pending.size());

        for (OutboxEvent event : pending) {
            try {
                String topic = event.topic();
                if (topic == null || topic.isBlank()) {
                    log.warn("Outbox event [{}] has no topic — skipping", event.id());
                    continue;
                }

                // Key = aggregateId — guarantees ordering per aggregate in Kafka partitions
                kafkaTemplate.send(topic, event.aggregateId().toString(), event.payload())
                        .thenAccept(result -> {
                            outboxRepository.markPublished(event.id());
                            log.debug("Published event [{}] to topic [{}]", event.id(), topic);
                        })
                        .exceptionally(ex -> {
                            log.error("Failed to publish event [{}] to Kafka: {}",
                                    event.id(), ex.getMessage());
                            return null;
                        });

            } catch (Exception e) {
                log.error("Unexpected error publishing outbox event [{}]: {}",
                        event.id(), e.getMessage(), e);
            }
        }
    }
}
