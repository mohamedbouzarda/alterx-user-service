package org.dxc.userservice.user.features.commands.delete_user.application;

import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.delete_user.application.port.in.IDeleteUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the DeleteUser use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Mark as DELETED via domain method — raises UserDeletedEvent</li>
 *   <li>Persist the soft-deleted aggregate</li>
 *   <li>Delete the account from the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <p>Soft delete — the user row is kept in the DB for audit trail.
 * Status transitions to DELETED, Keycloak account is permanently removed.
 */
public class DeleteUserHandler implements IDeleteUserHandler {

    private static final Logger log = LoggerFactory.getLogger(DeleteUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public DeleteUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(DeleteUserCommand command) {
        if (command.userId().equals(command.callerId())) {
            throw new BadRequestException("You cannot delete your own account.");
        }

        log.info("Deleting user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.delete();
        userRepository.save(user);

        identityProviderPort.disableUser(user.getExternalAuthId());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] deleted successfully", command.userId());
    }
}