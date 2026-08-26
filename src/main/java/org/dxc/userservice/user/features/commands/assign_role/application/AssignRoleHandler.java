package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.assign_role.application.port.in.IAssignRoleHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the AssignRole use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Assign role via domain method — raises RoleAssignedEvent,
 *       throws if user already holds the role or is INACTIVE</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync role assignment to the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class AssignRoleHandler implements IAssignRoleHandler {

    private static final Logger log = LoggerFactory.getLogger(AssignRoleHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public AssignRoleHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(AssignRoleCommand command) {
        log.info("Assigning role [{}] to user [{}]", command.role(), command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.assignRole(command.role());
        userRepository.save(user);

        identityProviderPort.assignRole(user.getExternalAuthId(), command.role());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("Role [{}] assigned to user [{}] successfully", command.role(), command.userId());
    }
}