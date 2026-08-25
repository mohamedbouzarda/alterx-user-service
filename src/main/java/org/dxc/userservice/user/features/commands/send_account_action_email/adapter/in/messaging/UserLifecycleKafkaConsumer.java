package org.dxc.userservice.user.features.commands.send_account_action_email.adapter.in.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.dxc.userservice.user.features.commands.create_user.adapter.out.messaging.producer.UserCreatedIntegrationEvent;
import org.dxc.userservice.user.features.commands.reset_password.adapter.out.messaging.producer.PasswordResetRequestedIntegrationEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.send_account_action_email.application.SendAccountSetupEmailCommand;
import org.dxc.userservice.user.features.commands.send_account_action_email.application.port.in.ISendAccountSetupEmailHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Kafka inbound adapter for the send_account_action_email feature.
 *
 * <p>Listens to the shared User notification topic and dispatches the two event
 * types owned by this feature to {@link ISendAccountSetupEmailHandler}:
 * <ul>
 *   <li>{@code USER_CREATED} — new user needs to verify email and set password</li>
 *   <li>{@code PASSWORD_RESET_REQUESTED} — existing user needs to set a new password.
 *       Keycloak automatically skips VERIFY_EMAIL if the email is already verified.</li>
 * </ul>
 */
@Component
public class UserLifecycleKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserLifecycleKafkaConsumer.class);

    private final ISendAccountSetupEmailHandler handler;
    private final ObjectMapper objectMapper;

    public UserLifecycleKafkaConsumer(ISendAccountSetupEmailHandler handler, ObjectMapper objectMapper) {
        this.handler = handler;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${app.kafka.topics.produced.notification-events}",
                   groupId = "${spring.kafka.consumer.group-id}")
    public void onUserNotificationEvent(ConsumerRecord<String, String> record) throws Exception {
        String eventType = eventType(record);
        switch (eventType) {
            case "USER_CREATED" -> handleUserCreated(record.value());
            case "PASSWORD_RESET_REQUESTED" -> handlePasswordResetRequested(record.value());
            default -> log.debug("Ignoring notification event type [{}]", eventType);
        }
    }

    private String eventType(ConsumerRecord<String, String> record) {
        Header eventType = record.headers().lastHeader("eventType");
        if (eventType == null || eventType.value() == null) {
            throw new IllegalArgumentException("User notification event is missing the eventType header");
        }
        return new String(eventType.value(), StandardCharsets.UTF_8);
    }

    private void handleUserCreated(String payload) throws Exception {
        UserCreatedIntegrationEvent event = objectMapper.readValue(payload, UserCreatedIntegrationEvent.class);
        log.debug("UserCreatedEvent received for user [{}]", event.userId());
        handler.handle(new SendAccountSetupEmailCommand(ExternalAuthId.of(event.externalAuthId())));
    }

    private void handlePasswordResetRequested(String payload) throws Exception {
        PasswordResetRequestedIntegrationEvent event =
                objectMapper.readValue(payload, PasswordResetRequestedIntegrationEvent.class);
        log.debug("PasswordResetRequestedEvent received for user [{}]", event.userId());
        handler.handle(new SendAccountSetupEmailCommand(ExternalAuthId.of(event.externalAuthId())));
    }
}
