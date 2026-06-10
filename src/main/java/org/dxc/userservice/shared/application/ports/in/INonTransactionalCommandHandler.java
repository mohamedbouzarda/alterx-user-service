package org.dxc.userservice.shared.application.ports.in;

/**
 * Input port for commands that must NOT run inside a shared transaction.
 *
 * <p>Handlers that implement this interface are registered as Spring beans by
 * {@code ApplicationLayerScannerConfig} but are intentionally skipped by
 * {@code TransactionalDecoratorProcessor} — no {@link org.springframework.transaction.support.TransactionTemplate}
 * is wrapped around their {@code handle()} call.
 *
 * <h3>Typical use-case</h3>
 * <p>Bulk / batch operations where each unit of work must be isolated in its own
 * transaction. Example: {@code ImportUsersHandler} delegates to
 * {@code ICreateUserHandler} once per row; because no outer transaction exists,
 * each inner {@code ICreateUserHandler.handle()} call creates a fresh transaction
 * (REQUIRED propagation — new tx when none present). A failure on row N rolls back
 * only row N; all other rows are unaffected.
 *
 * <h3>Contrast with {@link IReturnCommandHandler}</h3>
 * <p>{@code IReturnCommandHandler} gives you a single all-or-nothing transaction.
 * {@code INonTransactionalCommandHandler} gives you per-unit isolation with
 * best-effort semantics.
 *
 * @param <R> the return type
 * @param <C> the command type
 */
public interface INonTransactionalCommandHandler<R, C> {
    R handle(C command);
}
