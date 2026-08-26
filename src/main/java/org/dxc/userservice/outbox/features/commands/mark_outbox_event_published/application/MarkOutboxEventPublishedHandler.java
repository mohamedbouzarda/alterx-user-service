package org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application;

import org.dxc.userservice.outbox.domain.entities.OutboxEvent;
import org.dxc.userservice.outbox.domain.repository.IOutboxEventRepository;
import org.dxc.userservice.outbox.features.commands.mark_outbox_event_published.application.port.in.IMarkOutboxEventPublishedHandler;
import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;

/**
 * Application handler for the mark outbox event published use case.
 *
 */
public class MarkOutboxEventPublishedHandler implements IMarkOutboxEventPublishedHandler {
    private final IOutboxEventRepository outboxEventRepository;

    public MarkOutboxEventPublishedHandler(IOutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }
    /**
     * Executes the application request.
     *
     * @param command command to handle
     */
    @Override
    public void handle(MarkOutboxEventPublishedCommand command) {
        OutboxEvent outboxEvent = outboxEventRepository.findById(command.outboxEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Outbox event", command.outboxEventId()));
        outboxEvent.markPublished();
        outboxEventRepository.save(outboxEvent);
    }
}
