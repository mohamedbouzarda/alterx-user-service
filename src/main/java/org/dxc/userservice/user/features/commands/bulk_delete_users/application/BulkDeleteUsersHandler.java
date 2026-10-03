package org.dxc.userservice.user.features.commands.bulk_delete_users.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersResult.BulkDeleteFailure;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.port.in.IBulkDeleteUsersHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handler for the BulkDeleteUsers use case.
 *
 * <h3>Orchestration</h3>
 * <ol>
 *   <li>Iterate over {@link BulkDeleteUsersCommand#userIds()} — one user per ID.</li>
 *   <li>For each ID, run the exact same steps as {@code DeleteUserHandler}
 *       (load → soft-delete via the domain method → persist → disable in the
 *       identity provider → publish events) inside its own transaction.</li>
 *   <li>Catch any exception per ID, record a {@link BulkDeleteFailure}, and
 *       continue — best-effort, non-aborting.</li>
 *   <li>Return a {@link BulkDeleteUsersResult} with total / succeeded / failed counts.</li>
 * </ol>
 *
 * <h3>Transaction isolation</h3>
 * <p>This handler is non-transactional (implements {@code IBulkCommandHandler}) so
 * {@code TransactionalDecoratorProcessor} skips it. Each ID is wrapped in its own
 * {@link TransactionTemplate} boundary — a failure on one user rolls back only
 * that user's transaction.
 *
 * <h3>Why the delete logic is inlined rather than delegating to {@code IDeleteUserHandler}</h3>
 * <p>{@code DeleteUserHandler} is itself wrapped in a transactional proxy by
 * {@code TransactionalDecoratorProcessor}. Calling it from inside this handler's
 * own {@link TransactionTemplate} would nest two independently-managed transaction
 * boundaries around the same unit of work. {@code ImportUsersHandler} avoids the
 * same problem for user creation by inlining the steps instead of calling
 * {@code ICreateUserHandler} — this handler follows the same precedent.
 *
 * <h3>No Spring annotations</h3>
 * <p>Registered as a bean by {@code ApplicationLayerScannerConfig} via
 * {@code IBulkCommandHandler}. Not wrapped by {@code TransactionalDecoratorProcessor}.
 */
public class BulkDeleteUsersHandler implements IBulkDeleteUsersHandler {

    private static final Logger log = LoggerFactory.getLogger(BulkDeleteUsersHandler.class);

    private final IUserRepository       userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher       eventPublisher;
    private final TransactionTemplate   transactionTemplate;

    public BulkDeleteUsersHandler(IUserRepository userRepository,
                                  IIdentityProviderPort identityProviderPort,
                                  IEventPublisher eventPublisher,
                                  TransactionTemplate transactionTemplate) {
        this.userRepository       = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher       = eventPublisher;
        this.transactionTemplate  = transactionTemplate;
    }

    @Override
    public BulkDeleteUsersResult handle(BulkDeleteUsersCommand command) {
        log.info("Starting bulk delete of {} user(s)", command.userIds().size());

        List<UUID>             succeeded = new ArrayList<>();
        List<BulkDeleteFailure> failed   = new ArrayList<>();

        for (UUID userId : command.userIds()) {
            try {
                deleteUser(userId, command.callerId());
                succeeded.add(userId);
                log.debug("User [{}] deleted.", userId);
            } catch (Exception e) {
                log.warn("User [{}] could not be deleted: {}", userId, e.getMessage());
                failed.add(new BulkDeleteFailure(userId, e.getMessage()));
            }
        }

        BulkDeleteUsersResult result = new BulkDeleteUsersResult(
                command.userIds().size(),
                List.copyOf(succeeded),
                List.copyOf(failed)
        );

        log.info("Bulk delete done — total={}, succeeded={}, failed={}",
                result.total(), result.succeeded().size(), result.failed().size());

        return result;
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private void deleteUser(UUID userId, UUID callerId) {
        if (userId.equals(callerId)) {
            throw new IllegalArgumentException("You cannot delete your own account.");
        }

        transactionTemplate.executeWithoutResult(status -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", userId));

            user.delete();
            userRepository.save(user);

            identityProviderPort.disableUser(user.getExternalAuthId());
            eventPublisher.publishAll(user.pullDomainEvents());
        });
    }
}
