package org.dxc.userservice.user.adapter.out.messaging.integration.mapper;

import org.dxc.userservice.user.adapter.out.messaging.integration.events.*;
import org.dxc.userservice.user.domain.events.*;
import org.mapstruct.Mapper;

import java.util.UUID;

/**
 * MapStruct mapper — converts domain events to integration events.
 *
 * <p>Domain events carry Value Objects (Email, FirstName, etc.).
 * Integration events carry only primitives (String, UUID, Instant).
 *
 * <p>This mapper is the boundary between the domain layer and Kafka.
 */
@Mapper(componentModel = "spring")
public interface DomainEventToIntegrationEventMapper {

    default UserCreatedIntegrationEvent toIntegration(UserCreatedEvent event) {
        return new UserCreatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getFirstName().value(),
                event.getLastName().value(),
                event.getEmail().value(),
                event.getPhone().value(),
                event.getBirthday().value(),
                event.getOccurredOn()
        );
    }

    default UserUpdatedIntegrationEvent toIntegration(UserUpdatedEvent event) {
        return new UserUpdatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getFirstName().value(),
                event.getLastName().value(),
                event.getPhone().value(),
                event.getBirthday().value(),
                event.getOccurredOn()
        );
    }

    default UserActivatedIntegrationEvent toIntegration(UserActivatedEvent event) {
        return new UserActivatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }

    default UserDeactivatedIntegrationEvent toIntegration(UserDeactivatedEvent event) {
        return new UserDeactivatedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }

    default UserDeletedIntegrationEvent toIntegration(UserDeletedEvent event) {
        return new UserDeletedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }

    default RoleAssignedIntegrationEvent toIntegration(RoleAssignedEvent event) {
        return new RoleAssignedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getRole().name(),
                event.getOccurredOn()
        );
    }

    default RoleRevokedIntegrationEvent toIntegration(RoleRevokedEvent event) {
        return new RoleRevokedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getRole().name(),
                event.getOccurredOn()
        );
    }

    default PasswordResetRequestedIntegrationEvent toIntegration(PasswordResetRequestedEvent event) {
        return new PasswordResetRequestedIntegrationEvent(
                (UUID) event.getAggregateRootId(),
                event.getExternalAuthId() != null ? event.getExternalAuthId().value() : null,
                event.getOccurredOn()
        );
    }
}
