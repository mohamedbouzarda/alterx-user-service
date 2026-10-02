package org.dxc.userservice.user.features.commands.assign_role.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserRole;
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
 *   <li>Assign each requested role via the domain method, in order — each call
 *       raises a RoleAssignedEvent and throws if the user already holds that
 *       role, is INACTIVE, or the assignment would combine ADMIN with another
 *       role. Since nothing is persisted yet at this point, a failure on any
 *       one role aborts the whole request — no partial assignment.</li>
 *   <li>Persist the updated aggregate once</li>
 *   <li>Sync each role assignment to the identity provider</li>
 *   <li>Publish all accumulated domain events to the Outbox in one call</li>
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
        log.info("Assigning role(s) {} to user [{}]", command.roles(), command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        for (UserRole role : command.roles())
            user.assignRole(role);
        userRepository.save(user);

        for (UserRole role : command.roles())
            identityProviderPort.assignRole(user.getExternalAuthId(), role);
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("Role(s) {} assigned to user [{}] successfully", command.roles(), command.userId());
    }
}