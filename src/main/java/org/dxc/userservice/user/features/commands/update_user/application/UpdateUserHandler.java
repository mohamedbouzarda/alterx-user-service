package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.update_user.application.port.in.IUpdateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the UpdateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate by ID — fail fast if not found</li>
 *   <li>Apply profile changes via {@code updateProfile()} — raises UserUpdatedEvent</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync name changes to the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <p>No {@code @Service}, no {@code @Transactional} — managed by
 * {@code ApplicationLayerScannerConfig} and {@code TransactionalDecoratorProcessor}.
 */
public class UpdateUserHandler implements IUpdateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(UpdateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public UpdateUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(UpdateUserCommand command) {
        log.info("Updating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        // Apply changes — only non-null fields are updated
        user.updateProfile(
                command.firstName(),
                command.lastName(),
                command.phone(),
                command.birthday(),
                command.teamId()
        );

        userRepository.save(user);

        // Sync name to identity provider if first or last name changed
        if (command.firstName() != null || command.lastName() != null) {
            identityProviderPort.updateProfile(
                    user.getExternalAuthId(),
                    user.getFirstName(),
                    user.getLastName()
            );
        }

        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] updated successfully", command.userId());
    }
}