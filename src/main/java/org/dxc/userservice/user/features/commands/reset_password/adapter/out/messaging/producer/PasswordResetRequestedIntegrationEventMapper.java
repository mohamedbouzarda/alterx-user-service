package org.dxc.userservice.user.features.commands.reset_password.adapter.out.messaging.producer;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.adapter.in.OutboxEventMapper;
import org.dxc.userservice.user.domain.events.PasswordResetRequestedEvent;
import org.springframework.stereotype.Component;

/** Maps a password-reset domain event to its stable integration contract. */
@Component
public class PasswordResetRequestedIntegrationEventMapper
        implements OutboxEventMapper<PasswordResetRequestedEvent, PasswordResetRequestedIntegrationEvent> {

    @Override
    public PasswordResetRequestedIntegrationEvent map(PasswordResetRequestedEvent event) {
        return new PasswordResetRequestedIntegrationEvent(
                event.getAggregateRootId(), event.getExternalAuthId(), event.getOccurredOn());
    }
}
