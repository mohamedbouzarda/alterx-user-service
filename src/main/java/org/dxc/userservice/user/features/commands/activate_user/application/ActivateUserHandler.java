package org.dxc.userservice.user.features.commands.activate_user.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.activate_user.application.port.in.IActivateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the ActivateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Activate via domain method — raises UserActivatedEvent,
 *       throws if already ACTIVE</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Enable the account in the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class ActivateUserHandler implements IActivateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(ActivateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public ActivateUserHandler(IUserRepository userRepository,
                               IIdentityProviderPort identityProviderPort,
                               IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(ActivateUserCommand command) {
        log.info("Activating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.activate();
        userRepository.save(user);

        identityProviderPort.enableUser(user.getExternalAuthId());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] activated successfully", command.userId());
    }
}