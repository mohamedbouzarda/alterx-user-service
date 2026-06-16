package org.dxc.userservice.user.features.commands.import_users.application;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.import_users.application.port.in.IImportUsersHandler;
import org.dxc.userservice.user.features.commands.import_users.application.port.out.IUserCreationPort;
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
 *   <li>Iterate over {@link ImportUsersCommand#rows()} — one {@link UserImportRow} per user.</li>
 *   <li>Parse and validate each row into domain Value Objects.</li>
 *   <li>Delegate to {@link IUserCreationPort#createUser} — implemented by
 *       {@code UserCreationAdapter} which runs each creation in its own transaction.</li>
 *   <li>Catch any exception per row, record an {@link ImportRowFailure}, and continue
 *       — best-effort, non-aborting.</li>
 *   <li>Return an {@link ImportUsersResult} with total / succeeded / failed counts.</li>
 * </ol>
 *
 * <h3>Transaction isolation</h3>
 * <p>This handler is non-transactional (implements {@code INonTransactionalCommandHandler}).
 * Each {@code userCreationPort.createUser()} call is wrapped in its own {@code @Transactional}
 * boundary inside {@code UserCreationAdapter}. A failure on row N rolls back only row N.
 *
 * <h3>No Spring annotations</h3>
 * <p>Registered as a bean by {@code ApplicationLayerScannerConfig} via
 * {@code INonTransactionalCommandHandler}. Not wrapped by {@code TransactionalDecoratorProcessor}.
 */
public class ImportUsersHandler implements IImportUsersHandler {

    private static final Logger log = LoggerFactory.getLogger(ImportUsersHandler.class);

    private final IUserCreationPort userCreationPort;

    public ImportUsersHandler(IUserCreationPort userCreationPort) {
        this.userCreationPort = userCreationPort;
    }

    @Override
    public ImportUsersResult handle(ImportUsersCommand command) {
        log.info("Starting import of {} row(s)", command.rows().size());

        List<UUID>             succeeded = new ArrayList<>();
        List<ImportRowFailure> failed    = new ArrayList<>();

        for (UserImportRow row : command.rows()) {
            try {
                UUID userId = createUserFromRow(row);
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

    private UUID createUserFromRow(UserImportRow row) {
        LocalDate birthday;
        try {
            birthday = LocalDate.parse(row.birthday());
        } catch (DateTimeParseException e) {
            throw new InvalidValueObjectException(
                    "Row " + row.rowIndex() + ": invalid birthday \"" + row.birthday() +
                    "\" — expected yyyy-MM-dd.");
        }

        return userCreationPort.createUser(
                FirstName.of(row.firstName()),
                LastName.of(row.lastName()),
                Email.of(row.email()),
                PhoneNumber.of(row.phone()),
                Birthday.of(birthday)
        );
    }
}
