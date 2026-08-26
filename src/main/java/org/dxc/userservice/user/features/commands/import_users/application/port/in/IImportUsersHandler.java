package org.dxc.userservice.user.features.commands.import_users.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IBulkCommandHandler;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult;

/**
 * Input port for the ImportUsers use case.
 *
 * <p>Extends {@link IBulkCommandHandler} so that {@code ImportUsersHandler} is
 * registered as a Spring bean but skipped by {@code TransactionalDecoratorProcessor}.
 * Each row's user creation runs in its own transaction inside
 * {@code UserCreationAdapter} — a failure on row N rolls back only that row.
 */
public interface IImportUsersHandler
        extends IBulkCommandHandler<ImportUsersResult, ImportUsersCommand> {
}
