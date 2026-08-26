package org.dxc.userservice.seedwork.application.ports.in;

/**
 * Input port for bulk / batch commands that manage per-unit transaction isolation.
 *
 * <p>Handlers that implement this interface are registered as Spring beans by
 * {@code ApplicationLayerScannerConfig} but are intentionally skipped by
 * {@code TransactionalDecoratorProcessor} — no single {@link org.springframework.transaction.support.TransactionTemplate}
 * is wrapped around their {@code handle()} call.
 *
 * <h3>Typical use-case</h3>
 * <p>Bulk operations where each unit of work must commit independently.
 * Example: {@code ImportUsersHandler} creates one user per CSV/JSON row.
 * Each creation runs in its own {@code @Transactional} boundary inside
 * {@code UserCreationAdapter}. A failure on row N rolls back only row N;
 * all other rows are unaffected — best-effort, non-aborting semantics.
 *
 * <h3>Contrast with {@link IReturnCommandHandler}</h3>
 * <p>{@code IReturnCommandHandler} gives you a single all-or-nothing transaction.
 * {@code IBulkCommandHandler} gives you per-unit isolation with best-effort semantics.
 *
 * @param <R> the return type (typically a summary result, e.g. succeeded/failed counts)
 * @param <C> the command type
 */
public interface IBulkCommandHandler<R, C> {
    R handle(C command);
}
