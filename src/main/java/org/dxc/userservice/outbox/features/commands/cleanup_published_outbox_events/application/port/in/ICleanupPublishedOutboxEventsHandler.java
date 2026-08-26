package org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.outbox.features.commands.cleanup_published_outbox_events.application.CleanupPublishedOutboxEventsCommand;

/**
 * Application handler for the cleanup published outbox events use case.
 *
 */
public interface ICleanupPublishedOutboxEventsHandler extends IVoidCommandHandler<CleanupPublishedOutboxEventsCommand> {
}
