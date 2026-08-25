package org.dxc.userservice.user.features.commands.activate_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.UserActivatedEvent;
import org.springframework.stereotype.Component;

/** Maps a user-activated domain event to its stable integration contract. */
@Component
public class UserActivatedIntegrationEventMapper
        implements OutboxEventMapper<UserActivatedEvent, UserActivatedIntegrationEvent> {

    @Override
    public UserActivatedIntegrationEvent map(UserActivatedEvent event) {
        return new UserActivatedIntegrationEvent(
                event.getAggregateRootId(), event.getExternalAuthId(), event.getOccurredOn());
    }
}
