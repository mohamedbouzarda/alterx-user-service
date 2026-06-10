package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Handler for the CreateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Check email uniqueness in the DB — fast fail before calling the IdP</li>
 *   <li>Create the account in the identity provider (no credentials) — required actions
 *       {@code VERIFY_EMAIL} and {@code UPDATE_PASSWORD} are set automatically</li>
 *   <li>Build the User aggregate via Step Builder, passing the ExternalAuthId directly</li>
 *   <li>Persist the fully-formed aggregate in a single save</li>
 *   <li>Publish domain events to the Outbox</li>
 *   <li>Send the account setup email (best-effort) — if the email fails, a warning is logged
 *       but user creation still succeeds</li>
 * </ol>
 *
 * <h3>No Spring annotations</h3>
 * <p>No {@code @Service}, no {@code @Transactional} — registered as a bean
 * by {@code ApplicationLayerScannerConfig} and wrapped in a transaction
 * by {@code TransactionalDecoratorProcessor}.
 *
 * <h3>Single save</h3>
 * <p>The IdP is called first so its result is available at build time.
 * The aggregate is therefore complete when {@code save()} is called — no second
 * save and no {@code linkExternalAuthId} mutator needed.
 */
public class CreateUserHandler implements ICreateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(CreateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public CreateUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public UUID handle(CreateUserCommand command) {
        log.info("Creating user with email [{}]", command.email().value());

        // 1. Email uniqueness check — cheaper than calling the IdP
        if (userRepository.existsByEmail(command.email())) {
            throw new DuplicateResourceException("User", command.email().value());
        }

        // 2. Create account in the identity provider (no password — user sets own via email link)
        ExternalAuthId externalAuthId = identityProviderPort.createUser(
                command.firstName(),
                command.lastName(),
                command.email()
        );

        // 3. Build the fully-formed aggregate — ExternalAuthId already known
        User user = User.createUserBuilder()
                .firstName(command.firstName())
                .lastName(command.lastName())
                .email(command.email())
                .phone(command.phone())
                .birthday(command.birthday())
                .externalAuthId(externalAuthId)
                .build();

        // 4. Single save — aggregate is complete
        userRepository.save(user);

        // 5. Publish domain events to Outbox (same transaction)
        eventPublisher.publishAll(user.pullDomainEvents());

        // 6. Send VERIFY_EMAIL + UPDATE_PASSWORD email link (best-effort)
        try {
            identityProviderPort.sendAccountSetupEmail(externalAuthId);
        } catch (Exception e) {
            log.warn("Account setup email could not be sent for user [{}]: {}",
                    user.getId(), e.getMessage());
        }

        log.info("User [{}] created successfully with externalAuthId [{}]",
                user.getId(), externalAuthId.value());

        return user.getId();
    }
}
