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
 *   <li>Build the User aggregate via Step Builder — raises UserCreatedEvent internally</li>
 *   <li>Persist the User (without externalAuthId yet)</li>
 *   <li>Create the account in the identity provider — returns ExternalAuthId</li>
 *   <li>Link the ExternalAuthId to the aggregate and persist again</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <h3>No Spring annotations</h3>
 * <p>No {@code @Service}, no {@code @Transactional} — registered as a bean
 * by {@code ApplicationLayerScannerConfig} and wrapped in a transaction
 * by {@code TransactionalDecoratorProcessor}.
 *
 * <h3>Why persist twice?</h3>
 * <p>The User row must exist in the DB before calling the IdP so that if the
 * IdP call fails, the transaction rolls back cleanly — no orphan user in the DB.
 * After the IdP call succeeds, we update the same row with the ExternalAuthId.
 * Both saves happen in the same transaction.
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

        // 2. Build the aggregate via Step Builder — raises UserCreatedEvent
        User user = User.createUserBuilder()
                .firstName(command.firstName())
                .lastName(command.lastName())
                .email(command.email())
                .phone(command.phone())
                .birthday(command.birthday())
                .build();

        // 3. Persist without externalAuthId — same transaction, rolls back if IdP fails
        userRepository.save(user);

        // 4. Create account in identity provider
        ExternalAuthId externalAuthId = identityProviderPort.createUser(
                command.firstName(),
                command.lastName(),
                command.email(),
                command.temporaryPassword()
        );

        // 5. Link ExternalAuthId and persist again
        user.linkExternalAuthId(externalAuthId);
        userRepository.save(user);

        // 6. Publish domain events to Outbox (same transaction)
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] created successfully with externalAuthId [{}]",
                user.getId(), externalAuthId.value());

        return user.getId();
    }
}