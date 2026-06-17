package org.dxc.userservice.user.adapter.out.messaging.integration.mapper;

import org.dxc.userservice.user.adapter.out.messaging.integration.events.*;
import org.dxc.userservice.user.domain.events.*;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Maps domain events to integration events for Kafka publishing.
 *
 * <p>Domain events carry primitives — this mapper copies fields directly
 * with no unwrapping needed.
 */
@Component
public class DomainEventToIntegrationEventMapper {

    public UserCreatedIntegrationEvent toIntegration(UserCreatedEvent event) {
        return new UserCreatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getFirstName(),
                event.getLastName(),
                event.getEmail(),
                event.getPhone(),
                event.getBirthday(),
                event.getOccurredOn()
        );
    }

    public UserUpdatedIntegrationEvent toIntegration(UserUpdatedEvent event) {
        return new UserUpdatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getFirstName(),
                event.getLastName(),
                event.getPhone(),
                event.getBirthday(),
                event.getOccurredOn()
        );
    }

    public UserActivatedIntegrationEvent toIntegration(UserActivatedEvent event) {
        return new UserActivatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getOccurredOn()
        );
    }

    public UserDeactivatedIntegrationEvent toIntegration(UserDeactivatedEvent event) {
        return new UserDeactivatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getOccurredOn()
        );
    }

    public UserDeletedIntegrationEvent toIntegration(UserDeletedEvent event) {
        return new UserDeletedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getOccurredOn()
        );
    }

    public RoleAssignedIntegrationEvent toIntegration(RoleAssignedEvent event) {
        return new RoleAssignedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getRole().name(),
                event.getOccurredOn()
        );
    }

    public RoleRevokedIntegrationEvent toIntegration(RoleRevokedEvent event) {
        return new RoleRevokedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getRole().name(),
                event.getOccurredOn()
        );
    }

    public PasswordResetRequestedIntegrationEvent toIntegration(PasswordResetRequestedEvent event) {
        return new PasswordResetRequestedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getOccurredOn()
        );
    }
}
