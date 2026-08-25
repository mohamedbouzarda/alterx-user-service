package org.dxc.userservice.user.features.commands.revoke_role.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.RoleRevokedEvent;
import org.springframework.stereotype.Component;

/**
 * Maps the role-revocation domain event to its stable external message contract.
 */
@Component
public class RoleRevokedIntegrationEventMapper
        implements OutboxEventMapper<RoleRevokedEvent, RoleRevokedIntegrationEvent> {

    @Override
    public RoleRevokedIntegrationEvent map(RoleRevokedEvent event) {
        return new RoleRevokedIntegrationEvent(
                event.getAggregateRootId(),
                event.getExternalAuthId(),
                event.getRole().name(),
                event.getOccurredOn()
        );
    }
}
