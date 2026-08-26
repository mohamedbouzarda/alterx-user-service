package org.dxc.userservice.outbox.features.commands.create_outbox_event.application.port.in;

import org.dxc.userservice.outbox.features.commands.create_outbox_event.application.CreateOutboxEventCommand;
import org.dxc.userservice.seedwork.application.ports.in.IReturnCommandHandler;

import java.util.UUID;

/**
 * Application handler for the create outbox event use case.
 *
 */
public interface ICreateOutboxEventHandler extends IReturnCommandHandler<UUID, CreateOutboxEventCommand> {
}
