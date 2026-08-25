package org.dxc.userservice.user.features.commands.create_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.UserCreatedEvent;
import org.springframework.stereotype.Component;

/** Maps a user-created domain event to its stable integration contract. */
@Component
public class UserCreatedIntegrationEventMapper
        implements OutboxEventMapper<UserCreatedEvent, UserCreatedIntegrationEvent> {

    @Override
    public UserCreatedIntegrationEvent map(UserCreatedEvent event) {
        return new UserCreatedIntegrationEvent(
                event.getAggregateRootId(), event.getExternalAuthId(), event.getFirstName(),
                event.getLastName(), event.getEmail(), event.getPhone(), event.getBirthday(), event.getOccurredOn());
    }
}
