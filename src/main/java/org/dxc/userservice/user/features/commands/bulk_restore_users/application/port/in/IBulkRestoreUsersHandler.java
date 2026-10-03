package org.dxc.userservice.user.features.commands.bulk_restore_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IBulkCommandHandler;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.BulkRestoreUsersCommand;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.BulkRestoreUsersResult;

/**
 * Input port for the BulkRestoreUsers use case.
 *
 * <p>Extends {@link IBulkCommandHandler} so that {@code BulkRestoreUsersHandler}
 * is registered as a Spring bean but skipped by {@code TransactionalDecoratorProcessor}.
 * Each user is restored in its own transaction — a failure on one user does not
 * roll back or block the restoration of the others.
 */
public interface IBulkRestoreUsersHandler
        extends IBulkCommandHandler<BulkRestoreUsersResult, BulkRestoreUsersCommand> {
}
