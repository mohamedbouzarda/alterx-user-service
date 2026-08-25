package org.dxc.userservice.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * User Service Kafka topic mappings.
 */
@ConfigurationProperties(prefix = "app.kafka.topics")
public class KafkaTopicProperties {
    private final Map<String, String> produced = new HashMap<>();
    private final Map<String, String> consumed = new HashMap<>();
    private final Map<String, String> outboxEventTypes = new HashMap<>();

    public Map<String, String> getProduced() {
        return produced;
    }

    public Map<String, String> getConsumed() {
        return consumed;
    }

    public Map<String, String> getOutboxEventTypes() {
        return outboxEventTypes;
    }

    /**
     * Resolves the Kafka topic configured for an outbox event type.
     *
     * @param eventType the domain outbox event type
     * @return the configured topic name
     * @throws IllegalArgumentException if no topic is configured for the event type
     */
    public String topicForOutboxEventType(String eventType) {
        String topic = outboxEventTypes.get(eventType);
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("No Kafka topic configured for outbox event type: " + eventType);
        }
        return topic;
    }
}
