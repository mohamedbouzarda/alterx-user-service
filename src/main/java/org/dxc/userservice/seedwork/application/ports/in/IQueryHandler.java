package org.dxc.userservice.seedwork.application.ports.in;

/**
 * Input port for queries (read-only operations).
 *
 * <p>Implemented by all query handlers — e.g. GetUserById, FilterUsers,
 * GetUsersByRole. Queries never modify state and are NOT wrapped in a
 * write transaction by {@code TransactionalDecoratorProcessor}.
 *
 * <p>Read adapters (JPA projections) may open their own read-only
 * transactions independently.
 *
 * @param <R> the return type (e.g. {@code UserResponse}, {@code PageResult<UserSummary>})
 * @param <Q> the query type carrying the filter/pagination parameters
 */
public interface IQueryHandler<R, Q> {
    R handle(Q query);
}