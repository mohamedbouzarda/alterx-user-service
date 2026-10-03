package org.dxc.userservice.user.features.commands.bulk_delete_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IBulkCommandHandler;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersCommand;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersResult;

/**
 * Input port for the BulkDeleteUsers use case.
 *
 * <p>Extends {@link IBulkCommandHandler} so that {@code BulkDeleteUsersHandler}
 * is registered as a Spring bean but skipped by {@code TransactionalDecoratorProcessor}.
 * Each user is deleted in its own transaction — a failure on one user does not
 * roll back or block the deletion of the others.
 */
public interface IBulkDeleteUsersHandler
        extends IBulkCommandHandler<BulkDeleteUsersResult, BulkDeleteUsersCommand> {
}
