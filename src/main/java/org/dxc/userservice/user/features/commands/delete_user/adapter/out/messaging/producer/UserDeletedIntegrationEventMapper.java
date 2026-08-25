package org.dxc.userservice.user.features.commands.delete_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.UserDeletedEvent;
import org.springframework.stereotype.Component;

/** Maps a user-deleted domain event to its stable integration contract. */
@Component
public class UserDeletedIntegrationEventMapper
        implements OutboxEventMapper<UserDeletedEvent, UserDeletedIntegrationEvent> {

    @Override
    public UserDeletedIntegrationEvent map(UserDeletedEvent event) {
        return new UserDeletedIntegrationEvent(
                event.getAggregateRootId(), event.getExternalAuthId(), event.getOccurredOn());
    }
}
