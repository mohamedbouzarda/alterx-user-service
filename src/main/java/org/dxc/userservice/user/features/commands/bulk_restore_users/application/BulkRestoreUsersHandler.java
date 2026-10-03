package org.dxc.userservice.user.features.commands.bulk_restore_users.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.BulkRestoreUsersResult.BulkRestoreFailure;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.port.in.IBulkRestoreUsersHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handler for the BulkRestoreUsers use case.
 *
 * <h3>Orchestration</h3>
 * <ol>
 *   <li>Iterate over {@link BulkRestoreUsersCommand#userIds()} — one user per ID.</li>
 *   <li>For each ID, run the exact same steps as {@code RestoreUserHandler}
 *       (load the soft-deleted aggregate → restore via the domain method →
 *       persist → re-enable in the identity provider) inside its own transaction.</li>
 *   <li>Catch any exception per ID, record a {@link BulkRestoreFailure}, and
 *       continue — best-effort, non-aborting.</li>
 *   <li>Return a {@link BulkRestoreUsersResult} with total / succeeded / failed counts.</li>
 * </ol>
 *
 * <h3>Transaction isolation</h3>
 * <p>This handler is non-transactional (implements {@code IBulkCommandHandler}) so
 * {@code TransactionalDecoratorProcessor} skips it. Each ID is wrapped in its own
 * {@link TransactionTemplate} boundary — a failure on one user rolls back only
 * that user's transaction. Mirrors {@code BulkDeleteUsersHandler}'s precedent for
 * why the restore logic is inlined here rather than delegating to
 * {@code IRestoreUserHandler}.
 *
 * <h3>No Spring annotations</h3>
 * <p>Registered as a bean by {@code ApplicationLayerScannerConfig} via
 * {@code IBulkCommandHandler}. Not wrapped by {@code TransactionalDecoratorProcessor}.
 */
public class BulkRestoreUsersHandler implements IBulkRestoreUsersHandler {

    private static final Logger log = LoggerFactory.getLogger(BulkRestoreUsersHandler.class);

    private final IUserRepository       userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final TransactionTemplate   transactionTemplate;

    public BulkRestoreUsersHandler(IUserRepository userRepository,
                                   IIdentityProviderPort identityProviderPort,
                                   TransactionTemplate transactionTemplate) {
        this.userRepository       = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.transactionTemplate  = transactionTemplate;
    }

    @Override
    public BulkRestoreUsersResult handle(BulkRestoreUsersCommand command) {
        log.info("Starting bulk restore of {} user(s)", command.userIds().size());

        List<UUID>              succeeded = new ArrayList<>();
        List<BulkRestoreFailure> failed   = new ArrayList<>();

        for (UUID userId : command.userIds()) {
            try {
                restoreUser(userId);
                succeeded.add(userId);
                log.debug("User [{}] restored.", userId);
            } catch (Exception e) {
                log.warn("User [{}] could not be restored: {}", userId, e.getMessage());
                failed.add(new BulkRestoreFailure(userId, e.getMessage()));
            }
        }

        BulkRestoreUsersResult result = new BulkRestoreUsersResult(
                command.userIds().size(),
                List.copyOf(succeeded),
                List.copyOf(failed)
        );

        log.info("Bulk restore done — total={}, succeeded={}, failed={}",
                result.total(), result.succeeded().size(), result.failed().size());

        return result;
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private void restoreUser(UUID userId) {
        transactionTemplate.executeWithoutResult(status -> {
            User user = userRepository.findDeletedById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Deleted user", userId));

            user.restore();
            userRepository.save(user);

            identityProviderPort.enableUser(user.getExternalAuthId());
        });
    }
}
