package org.dxc.userservice.shared.config;

import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Configures Kafka producers for the transactional outbox relay and consumers for inbound
 * integration events.
 *
 * <p>Spring Boot owns connection and serializer settings through {@link KafkaProperties}. This
 * configuration supplies the service-specific acknowledgement and bounded retry policy.
 */
@Configuration
public class KafkaConfig {

    private final KafkaProperties kafkaProperties;

    public KafkaConfig(KafkaProperties kafkaProperties) {
        this.kafkaProperties = kafkaProperties;
    }

    /**
     * Creates the producer factory used by the outbox relay.
     *
     * @return a producer factory built from configured Spring Boot Kafka properties
     */
    @Bean
    public ProducerFactory<String, String> producerFactory() {
        return new DefaultKafkaProducerFactory<>(kafkaProperties.buildProducerProperties());
    }

    /**
     * Creates the template used by the outbox relay to publish integration events.
     *
     * @return the configured Kafka template
     */
    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        KafkaTemplate<String, String> kafkaTemplate = new KafkaTemplate<>(producerFactory());
        kafkaTemplate.setObservationEnabled(kafkaProperties.getTemplate().isObservationEnabled());
        return kafkaTemplate;
    }

    /**
     * Creates the consumer factory used by inbound messaging adapters.
     *
     * @return a consumer factory built from configured Spring Boot Kafka properties
     */
    @Bean
    public ConsumerFactory<String, Object> consumerFactory() {
        return new DefaultKafkaConsumerFactory<>(kafkaProperties.buildConsumerProperties());
    }

    /**
     * Creates the listener factory with record acknowledgement and bounded retry handling.
     *
     * @return the listener container factory used by inbound Kafka adapters
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());

        ContainerProperties.AckMode configuredAckMode = kafkaProperties.getListener().getAckMode();
        factory.getContainerProperties().setAckMode(
                configuredAckMode == null ? ContainerProperties.AckMode.RECORD : configuredAckMode);
        factory.getContainerProperties().setMissingTopicsFatal(
                kafkaProperties.getListener().isMissingTopicsFatal());
        factory.getContainerProperties().setObservationEnabled(
                kafkaProperties.getListener().isObservationEnabled());
        factory.setCommonErrorHandler(new DefaultErrorHandler(new FixedBackOff(2000L, 3)));
        return factory;
    }
}
