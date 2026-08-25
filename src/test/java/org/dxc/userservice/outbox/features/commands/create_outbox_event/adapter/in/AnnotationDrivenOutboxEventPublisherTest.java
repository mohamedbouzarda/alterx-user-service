package org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.dxc.userservice.outbox.features.commands.create_outbox_event.application.CreateOutboxEventCommand;
import org.dxc.userservice.outbox.features.commands.create_outbox_event.application.port.in.ICreateOutboxEventHandler;
import org.dxc.userservice.user.domain.events.UserCreatedEvent;
import org.dxc.userservice.user.features.commands.assign_role.adapter.out.messaging.producer.RoleAssignedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.activate_user.adapter.out.messaging.producer.UserActivatedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.create_user.adapter.out.messaging.producer.UserCreatedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.deactivate_user.adapter.out.messaging.producer.UserDeactivatedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.delete_user.adapter.out.messaging.producer.UserDeletedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.reset_password.adapter.out.messaging.producer.PasswordResetRequestedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.revoke_role.adapter.out.messaging.producer.RoleRevokedIntegrationEventMapper;
import org.dxc.userservice.user.features.commands.update_user.adapter.out.messaging.producer.UserUpdatedIntegrationEventMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@DisplayName("AnnotationDrivenOutboxEventPublisher")
class AnnotationDrivenOutboxEventPublisherTest {

    @Test
    @DisplayName("given User integration contracts when registered then all mappings are valid")
    void given_user_integration_contracts_when_registered_then_all_mappings_are_valid() {
        new AnnotationDrivenOutboxEventPublisher(
                mock(ICreateOutboxEventHandler.class),
                objectMapper(),
                List.of(
                        new UserCreatedIntegrationEventMapper(),
                        new UserUpdatedIntegrationEventMapper(),
                        new UserActivatedIntegrationEventMapper(),
                        new UserDeactivatedIntegrationEventMapper(),
                        new UserDeletedIntegrationEventMapper(),
                        new RoleAssignedIntegrationEventMapper(),
                        new RoleRevokedIntegrationEventMapper(),
                        new PasswordResetRequestedIntegrationEventMapper()
                ),
                "org.dxc.userservice.user.features"
        );
    }

    @Test
    @DisplayName("given a user-created domain event when published then creates its stable outbox contract")
    void given_user_created_domain_event_when_published_then_creates_stable_outbox_contract() {
        ICreateOutboxEventHandler handler = mock(ICreateOutboxEventHandler.class);
        AnnotationDrivenOutboxEventPublisher publisher = new AnnotationDrivenOutboxEventPublisher(
                handler,
                objectMapper(),
                List.of(new UserCreatedIntegrationEventMapper()),
                "org.dxc.userservice.user.features.commands.create_user.adapter.out.messaging.producer"
        );
        UUID userId = UUID.randomUUID();
        Instant occurredOn = Instant.parse("2026-08-25T00:00:00Z");
        UserCreatedEvent event = new UserCreatedEvent(
                userId,
                UUID.randomUUID().toString(),
                "Fatima",
                "Zahrae",
                "fatima@example.test",
                "+212600000000",
                LocalDate.of(1995, 6, 15),
                occurredOn
        );

        publisher.publishAll(List.of(event));

        ArgumentCaptor<CreateOutboxEventCommand> captor =
                ArgumentCaptor.forClass(CreateOutboxEventCommand.class);
        verify(handler).handle(captor.capture());
        assertThat(captor.getValue().id()).isEqualTo(event.getEventId());
        assertThat(captor.getValue().eventType()).isEqualTo("USER_CREATED");
        assertThat(captor.getValue().aggregateId()).isEqualTo(userId);
        assertThat(captor.getValue().occurredOn()).isEqualTo(occurredOn);
        assertThat(captor.getValue().payload())
                .contains("\"userId\":\"" + userId + "\"")
                .contains("\"email\":\"fatima@example.test\"");
    }

    private ObjectMapper objectMapper() {
        return new ObjectMapper().registerModule(new JavaTimeModule());
    }
}
