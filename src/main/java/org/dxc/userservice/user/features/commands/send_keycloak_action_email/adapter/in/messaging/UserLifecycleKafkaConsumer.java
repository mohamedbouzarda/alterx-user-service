package org.dxc.userservice.user.features.commands.send_keycloak_action_email.adapter.in.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxc.userservice.user.adapter.out.messaging.integration.events.PasswordResetRequestedIntegrationEvent;
import org.dxc.userservice.user.adapter.out.messaging.integration.events.UserCreatedIntegrationEvent;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.SendAccountSetupEmailCommand;
import org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.port.in.ISendAccountSetupEmailHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka inbound adapter for the send_keycloak_action_email feature.
 *
 * <p>Listens to two topics and dispatches both to {@link ISendAccountSetupEmailHandler}:
 * <ul>
 *   <li>{@code user.created} — new user needs to verify email and set password</li>
 *   <li>{@code user.password-reset-requested} — existing user needs to set a new password.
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

    @KafkaListener(topics = "${kafka.topics.user-created}",
                   groupId = "${spring.kafka.consumer.group-id}")
    public void onUserCreated(String payload) throws Exception {
        UserCreatedIntegrationEvent event = objectMapper.readValue(payload, UserCreatedIntegrationEvent.class);
        log.debug("UserCreatedEvent received for user [{}]", event.userId());
        handler.handle(new SendAccountSetupEmailCommand(ExternalAuthId.of(event.externalAuthId())));
    }

    @KafkaListener(topics = "${kafka.topics.password-reset-requested}",
                   groupId = "${spring.kafka.consumer.group-id}")
    public void onPasswordResetRequested(String payload) throws Exception {
        PasswordResetRequestedIntegrationEvent event =
                objectMapper.readValue(payload, PasswordResetRequestedIntegrationEvent.class);
        log.debug("PasswordResetRequestedEvent received for user [{}]", event.userId());
        handler.handle(new SendAccountSetupEmailCommand(ExternalAuthId.of(event.externalAuthId())));
    }
}
