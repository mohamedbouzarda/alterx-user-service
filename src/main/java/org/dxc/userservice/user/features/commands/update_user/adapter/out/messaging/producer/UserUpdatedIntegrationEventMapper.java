package org.dxc.userservice.user.features.commands.update_user.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.UserUpdatedEvent;
import org.springframework.stereotype.Component;

/** Maps a user-updated domain event to its stable integration contract. */
@Component
public class UserUpdatedIntegrationEventMapper
        implements OutboxEventMapper<UserUpdatedEvent, UserUpdatedIntegrationEvent> {

    @Override
    public UserUpdatedIntegrationEvent map(UserUpdatedEvent event) {
        return new UserUpdatedIntegrationEvent(
                event.getAggregateRootId(), event.getFirstName(), event.getLastName(),
                event.getEmail(), event.getPhone(), event.getBirthday(), event.getOccurredOn());
    }
}
