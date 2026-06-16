package org.dxc.userservice.user.features.commands.send_keycloak_action_email.adapter.in.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.SendAccountSetupEmailCommand;
import org.dxc.userservice.user.features.commands.send_keycloak_action_email.application.port.in.ISendAccountSetupEmailHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@DisplayName("UserLifecycleKafkaConsumer")
class UserLifecycleKafkaConsumerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private ISendAccountSetupEmailHandler  handler;
    private ObjectMapper                   objectMapper;
    private UserLifecycleKafkaConsumer     sut;

    // =========================================================================
    // Fixtures partagées
    // =========================================================================

    private static final UUID   USER_ID          = UUID.randomUUID();
    private static final String EXTERNAL_AUTH_ID = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        handler = mock(ISendAccountSetupEmailHandler.class);
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        sut = new UserLifecycleKafkaConsumer(handler, objectMapper);
    }

    // =========================================================================
    // onUserCreated — user.created topic
    // =========================================================================

    @Nested
    @DisplayName("When onUserCreated receives a valid payload")
    class WhenOnUserCreated {

        private String validPayload() {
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

        @Test
        @DisplayName("should dispatch to handler with the ExternalAuthId extracted from the payload")
        void should_dispatch_to_handler_with_correct_external_auth_id() throws Exception {
            sut.onUserCreated(validPayload());

            ArgumentCaptor<SendAccountSetupEmailCommand> captor =
                    ArgumentCaptor.forClass(SendAccountSetupEmailCommand.class);
            verify(handler).handle(captor.capture());
            assertThat(captor.getValue().externalAuthId())
                    .isEqualTo(ExternalAuthId.of(EXTERNAL_AUTH_ID));
        }

        @Test
        @DisplayName("should call the handler exactly once per event")
        void should_call_handler_exactly_once() throws Exception {
            sut.onUserCreated(validPayload());

            verify(handler, times(1)).handle(any());
        }

        @Test
        @DisplayName("should propagate exception on malformed JSON payload")
        void should_throw_on_malformed_payload() {
            assertThatThrownBy(() -> sut.onUserCreated("{ not valid json }"))
                    .isInstanceOf(Exception.class);
        }
    }

    // =========================================================================
    // onPasswordResetRequested — user.password-reset-requested topic
    // =========================================================================

    @Nested
    @DisplayName("When onPasswordResetRequested receives a valid payload")
    class WhenOnPasswordResetRequested {

        private String validPayload() {
            return """
                    {
                        "userId": "%s",
                        "externalAuthId": "%s",
                        "occurredOn": "2024-01-01T00:00:00Z"
                    }
                    """.formatted(USER_ID, EXTERNAL_AUTH_ID);
        }

        @Test
        @DisplayName("should dispatch to handler with the ExternalAuthId extracted from the payload")
        void should_dispatch_to_handler_with_correct_external_auth_id() throws Exception {
            sut.onPasswordResetRequested(validPayload());

            ArgumentCaptor<SendAccountSetupEmailCommand> captor =
                    ArgumentCaptor.forClass(SendAccountSetupEmailCommand.class);
            verify(handler).handle(captor.capture());
            assertThat(captor.getValue().externalAuthId())
                    .isEqualTo(ExternalAuthId.of(EXTERNAL_AUTH_ID));
        }

        @Test
        @DisplayName("should call the handler exactly once per event")
        void should_call_handler_exactly_once() throws Exception {
            sut.onPasswordResetRequested(validPayload());

            verify(handler, times(1)).handle(any());
        }

        @Test
        @DisplayName("should propagate exception on malformed JSON payload")
        void should_throw_on_malformed_payload() {
            assertThatThrownBy(() -> sut.onPasswordResetRequested("{ not valid json }"))
                    .isInstanceOf(Exception.class);
        }
    }
}
