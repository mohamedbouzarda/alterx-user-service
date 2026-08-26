package org.dxc.userservice.user.features.commands.import_users.application;

import org.dxc.userservice.seedwork.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.domain.valueobjects.TeamId;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult.ImportRowFailure;
import org.dxc.userservice.user.features.commands.import_users.application.port.in.IImportUsersHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;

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
 *   <li>Orchestrate user creation inline: duplicate check → IdP provisioning →
 *       aggregate construction → persistence → event publishing.</li>
 *   <li>Catch any exception per row, record an {@link ImportRowFailure}, and continue
 *       — best-effort, non-aborting.</li>
 *   <li>Return an {@link ImportUsersResult} with total / succeeded / failed counts.</li>
 * </ol>
 *
 * <h3>Transaction isolation</h3>
 * <p>This handler is non-transactional (implements {@code IBulkCommandHandler}) so
 * {@code TransactionalDecoratorProcessor} skips it. Each row is wrapped in its own
 * {@link TransactionTemplate} boundary — a failure on row N rolls back only row N.
 *
 * <h3>No Spring annotations</h3>
 * <p>Registered as a bean by {@code ApplicationLayerScannerConfig} via
 * {@code IBulkCommandHandler}. Not wrapped by {@code TransactionalDecoratorProcessor}.
 */
public class ImportUsersHandler implements IImportUsersHandler {

    private static final Logger log = LoggerFactory.getLogger(ImportUsersHandler.class);

    private final IUserRepository       userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher       eventPublisher;
    private final ITeamService          teamService;
    private final TransactionTemplate   transactionTemplate;

    public ImportUsersHandler(IUserRepository userRepository,
                              IIdentityProviderPort identityProviderPort,
                              IEventPublisher eventPublisher,
                              ITeamService teamService,
                              TransactionTemplate transactionTemplate) {
        this.userRepository       = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher       = eventPublisher;
        this.teamService          = teamService;
        this.transactionTemplate  = transactionTemplate;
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

        FirstName   firstName = FirstName.of(row.firstName());
        LastName    lastName  = LastName.of(row.lastName());
        Email       email     = Email.of(row.email());
        PhoneNumber phone     = PhoneNumber.of(row.phone());
        Birthday    bday      = Birthday.of(birthday);
        TeamId      teamId    = (row.teamId() != null && !row.teamId().isBlank())
                ? TeamId.of(UUID.fromString(row.teamId())) : null;

        UUID campusId = null;
        if (teamId != null) {
            TeamHierarchyResponse hierarchy = teamService.getTeamHierarchy(teamId.value().toString())
                    .orElseThrow(() -> new ResourceNotFoundException("Team", teamId.value()));
            campusId = hierarchy.campusId();
        }

        final UUID finalCampusId = campusId;

        return transactionTemplate.execute(status -> {
            if (userRepository.existsByEmail(email))
                throw new DuplicateResourceException("User", email.value());

            ExternalAuthId externalAuthId = identityProviderPort.createUser(firstName, lastName, email);

            User user = User.createUserBuilder()
                    .firstName(firstName)
                    .lastName(lastName)
                    .email(email)
                    .phone(phone)
                    .birthday(bday)
                    .externalAuthId(externalAuthId)
                    .teamId(teamId)
                    .build();

            userRepository.save(user);
            eventPublisher.publishAll(user.pullDomainEvents());

            if (finalCampusId != null)
                identityProviderPort.setCampusAttribute(externalAuthId, finalCampusId);

            return user.getId();
        });
    }
}
