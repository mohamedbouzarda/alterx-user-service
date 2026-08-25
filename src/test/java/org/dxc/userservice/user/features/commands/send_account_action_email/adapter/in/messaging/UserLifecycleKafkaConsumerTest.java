package org.dxc.userservice.user.features.commands.send_account_action_email.adapter.in.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.send_account_action_email.application.SendAccountSetupEmailCommand;
import org.dxc.userservice.user.features.commands.send_account_action_email.application.port.in.ISendAccountSetupEmailHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@DisplayName("UserLifecycleKafkaConsumer")
class UserLifecycleKafkaConsumerTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EXTERNAL_AUTH_ID = UUID.randomUUID().toString();

    private ISendAccountSetupEmailHandler handler;
    private UserLifecycleKafkaConsumer sut;

    @BeforeEach
    void setUp() {
        handler = mock(ISendAccountSetupEmailHandler.class);
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        sut = new UserLifecycleKafkaConsumer(handler, objectMapper);
    }

    @Nested
    @DisplayName("given a USER_CREATED notification event")
    class GivenUserCreatedEvent {

        @Test
        @DisplayName("when consumed then dispatches the account action command")
        void given_user_created_when_consumed_then_dispatches_account_action_command() throws Exception {
            sut.onUserNotificationEvent(record("USER_CREATED", userCreatedPayload()));

            ArgumentCaptor<SendAccountSetupEmailCommand> captor =
                    ArgumentCaptor.forClass(SendAccountSetupEmailCommand.class);
            verify(handler).handle(captor.capture());
            assertThat(captor.getValue().externalAuthId())
                    .isEqualTo(ExternalAuthId.of(EXTERNAL_AUTH_ID));
        }

        @Test
        @DisplayName("when payload is malformed then propagates the deserialization failure")
        void given_user_created_when_payload_is_malformed_then_propagates_deserialization_failure() {
            assertThatThrownBy(() -> sut.onUserNotificationEvent(record("USER_CREATED", "{ invalid json }")))
                    .isInstanceOf(Exception.class);
        }
    }

    @Nested
    @DisplayName("given a PASSWORD_RESET_REQUESTED notification event")
    class GivenPasswordResetRequestedEvent {

        @Test
        @DisplayName("when consumed then dispatches the account action command")
        void given_password_reset_requested_when_consumed_then_dispatches_account_action_command() throws Exception {
            sut.onUserNotificationEvent(record("PASSWORD_RESET_REQUESTED", passwordResetPayload()));

            verify(handler, times(1)).handle(any());
        }
    }

    @Test
    @DisplayName("given another User notification event when consumed then ignores it")
    void given_other_notification_event_when_consumed_then_ignores_it() throws Exception {
        sut.onUserNotificationEvent(record("USER_UPDATED", "{}"));

        verifyNoInteractions(handler);
    }

    @Test
    @DisplayName("given a notification without event type when consumed then rejects it")
    void given_notification_without_event_type_when_consumed_then_rejects_it() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "user.notification-event.v1", 0, 0L, USER_ID.toString(), "{}");

        assertThatThrownBy(() -> sut.onUserNotificationEvent(record))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("eventType");
    }

    private ConsumerRecord<String, String> record(String eventType, String payload) {
        RecordHeaders headers = new RecordHeaders();
        headers.add("eventType", eventType.getBytes(StandardCharsets.UTF_8));
        return new ConsumerRecord<>(
                "user.notification-event.v1",
                0,
                0L,
                0L,
                TimestampType.CREATE_TIME,
                0,
                0,
                USER_ID.toString(),
                payload,
                headers,
                Optional.empty()
        );
    }

    private String userCreatedPayload() {
        return """
                {
                    "userId": "%s",
                    "externalAuthId": "%s",
                    "firstName": "Fatima",
                    "lastName": "Zahrae",
                    "email": "fatima@dxc.com",
                    "phone": "+212600000000",
                    "birthday": "1995-06-15",
                    "occurredOn": "2024-01-01T00:00:00Z"
                }
                """.formatted(USER_ID, EXTERNAL_AUTH_ID);
    }

    private String passwordResetPayload() {
        return """
                {
                    "userId": "%s",
                    "externalAuthId": "%s",
                    "occurredOn": "2024-01-01T00:00:00Z"
                }
                """.formatted(USER_ID, EXTERNAL_AUTH_ID);
    }
}
