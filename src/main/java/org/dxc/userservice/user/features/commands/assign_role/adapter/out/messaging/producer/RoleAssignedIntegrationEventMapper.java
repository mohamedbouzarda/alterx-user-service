package org.dxc.userservice.user.features.commands.assign_role.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.RoleAssignedEvent;
import org.springframework.stereotype.Component;

/**
 * Maps the role-assignment domain event to its stable external message contract.
 */
@Component
public class RoleAssignedIntegrationEventMapper
        implements OutboxEventMapper<RoleAssignedEvent, RoleAssignedIntegrationEvent> {

    @Override
    public RoleAssignedIntegrationEvent map(RoleAssignedEvent event) {
        return new RoleAssignedIntegrationEvent(
                event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getRole().name(),
                event.getOccurredOn()
        );
    }
}
