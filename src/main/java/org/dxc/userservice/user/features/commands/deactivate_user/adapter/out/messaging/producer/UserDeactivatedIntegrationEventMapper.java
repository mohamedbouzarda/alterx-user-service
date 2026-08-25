package org.dxc.userservice.user.features.commands.deactivate_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.UserDeactivatedEvent;
import org.springframework.stereotype.Component;

/** Maps a user-deactivated domain event to its stable integration contract. */
@Component
public class UserDeactivatedIntegrationEventMapper
        implements OutboxEventMapper<UserDeactivatedEvent, UserDeactivatedIntegrationEvent> {

    @Override
    public UserDeactivatedIntegrationEvent map(UserDeactivatedEvent event) {
        return new UserDeactivatedIntegrationEvent(
                event.getAggregateRootId(), event.getExternalAuthId(), event.getOccurredOn());
    }
}
