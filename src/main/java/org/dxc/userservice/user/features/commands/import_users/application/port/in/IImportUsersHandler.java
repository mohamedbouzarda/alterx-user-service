package org.dxc.userservice.user.features.commands.import_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.INonTransactionalCommandHandler;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult;

/**
 * Input port for the ImportUsers use case.
 *
 * <h3>Why INonTransactionalCommandHandler?</h3>
 * <p>The import is best-effort: a failure on row N must not affect rows N+1 … N+k.
 * This requires per-row transaction isolation, which is incompatible with a single
 * outer transaction.
 *
 * <p>By extending {@link INonTransactionalCommandHandler}, this handler is registered
 * as a Spring bean by {@code ApplicationLayerScannerConfig} but is deliberately skipped
 * by {@code TransactionalDecoratorProcessor} — no outer transaction is created.
 * Each inner {@code ICreateUserHandler.handle()} call therefore starts its own fresh
 * transaction (REQUIRED propagation, no parent transaction present). A failure on
 * one row rolls back only that row's transaction; all other rows are unaffected.
 */
public interface IImportUsersHandler
        extends INonTransactionalCommandHandler<ImportUsersResult, ImportUsersCommand> {
}
