package org.dxc.userservice.user.features.commands.deactivate_user.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.deactivate_user.application.port.in.IDeactivateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the DeactivateUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Deactivate via domain method — raises UserDeactivatedEvent,
 *       throws if already INACTIVE</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Disable the account in the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class DeactivateUserHandler implements IDeactivateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(DeactivateUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public DeactivateUserHandler(IUserRepository userRepository,
                                 IIdentityProviderPort identityProviderPort,
                                 IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(DeactivateUserCommand command) {
        log.info("Deactivating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.deactivate();
        userRepository.save(user);

        identityProviderPort.disableUser(user.getExternalAuthId());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] deactivated successfully", command.userId());
    }
}