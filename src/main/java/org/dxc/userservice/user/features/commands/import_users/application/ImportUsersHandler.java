package org.dxc.userservice.user.features.commands.import_users.application;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.dxc.userservice.user.features.commands.import_users.application.port.in.IImportUsersHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handler for the ImportUsers use case.
 *
 * <h3>Orchestration</h3>
 * <ol>
 *   <li>Iterate over {@link ImportUsersCommand#rows()} — one {@link UserImportRow}
 *       per user to create.</li>
 *   <li>For each row, build Value Objects (domain validation fires here) and
 *       delegate to {@link ICreateUserHandler#handle(CreateUserCommand)}.
 *       {@code ICreateUserHandler} handles everything: Keycloak account creation,
 *       aggregate persistence, Outbox event publishing, and account-setup email.
 *       {@link org.dxc.userservice.user.domain.events.UserCreatedEvent} is published
 *       per user — no new event type is needed.</li>
 *   <li>Catch any exception per row, record an {@link ImportRowFailure}, and
 *       continue — best-effort, non-aborting.</li>
 *   <li>Return an {@link ImportUsersResult} with total / succeeded / failed counts.</li>
 * </ol>
 *
 * <h3>Transaction isolation</h3>
 * <p>This class implements {@link IImportUsersHandler} which extends
 * {@code INonTransactionalCommandHandler} — no outer transaction.
 * Each {@code createUserHandler.handle()} call creates and commits its own
 * independent transaction (REQUIRED propagation, no parent transaction exists).
 * A failure on row N rolls back only row N; no other row is affected.
 *
 * <h3>No Spring annotations</h3>
 * <p>No {@code @Service}, no {@code @Transactional}.
 * Registered as a Spring bean by {@code ApplicationLayerScannerConfig} (found via
 * {@code INonTransactionalCommandHandler}).
 * Left unwrapped by {@code TransactionalDecoratorProcessor} because it does not
 * implement {@code IReturnCommandHandler} or {@code IVoidCommandHandler}.
 */
public class ImportUsersHandler implements IImportUsersHandler {

    private static final Logger log = LoggerFactory.getLogger(ImportUsersHandler.class);

    private final ICreateUserHandler createUserHandler;

    public ImportUsersHandler(ICreateUserHandler createUserHandler) {
        this.createUserHandler = createUserHandler;
    }

    @Override
    public ImportUsersResult handle(ImportUsersCommand command) {
        log.info("Starting import of {} row(s) — requester=[{}]",
                command.rows().size(), command.requesterId());

        List<UUID>             succeeded = new ArrayList<>();
        List<ImportRowFailure> failed    = new ArrayList<>();

        for (UserImportRow row : command.rows()) {
            try {
                CreateUserCommand createCmd = toCreateUserCommand(command.requesterId(), row);
                UUID userId = createUserHandler.handle(createCmd);
                succeeded.add(userId);
                log.debug("Row [{}] — user [{}] imported (id={}).",
                        row.rowIndex(), row.email(), userId);
            } catch (Exception e) {
                log.warn("Row [{}] — user [{}] failed: {}",
                        row.rowIndex(), row.email(), e.getMessage());
                failed.add(new ImportRowFailure(row.rowIndex(), e.getMessage()));
            }
        }

        ImportUsersResult result = new ImportUsersResult(
                command.rows().size(),
                List.copyOf(succeeded),
                List.copyOf(failed)
        );

        log.info("Import done — total={}, succeeded={}, failed={}",
                result.total(), result.succeeded().size(), result.failed().size());

        return result;
    }

    // ── private helpers ───────────────────────────────────────────────────────

    /**
     * Converts a raw {@link UserImportRow} into a {@link CreateUserCommand}.
     *
     * <p>Value Object factory methods throw {@link InvalidValueObjectException}
     * (a {@code RuntimeException}) if any field violates a domain invariant.
     * That exception propagates to the per-row catch block in {@link #handle}
     * and is recorded as an {@link ImportRowFailure}.
     */
    private CreateUserCommand toCreateUserCommand(UUID requesterId, UserImportRow row) {
        LocalDate birthday;
        try {
            birthday = LocalDate.parse(row.birthday());
        } catch (DateTimeParseException e) {
            throw new InvalidValueObjectException(
                    "Row " + row.rowIndex() + ": invalid birthday \"" + row.birthday() +
                    "\" — expected yyyy-MM-dd.");
        }

        return new CreateUserCommand(
                requesterId,
                FirstName.of(row.firstName()),
                LastName.of(row.lastName()),
                Email.of(row.email()),
                PhoneNumber.of(row.phone()),
                Birthday.of(birthday)
        );
    }
}
