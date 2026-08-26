package org.dxc.userservice.user.features.commands.revoke_role.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.revoke_role.application.port.in.IRevokeRoleHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the RevokeRole use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Revoke role via domain method — raises RoleRevokedEvent,
 *       throws if user does not hold the role</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync role revocation to the identity provider</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 */
public class RevokeRoleHandler implements IRevokeRoleHandler {

    private static final Logger log = LoggerFactory.getLogger(RevokeRoleHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public RevokeRoleHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(RevokeRoleCommand command) {
        log.info("Revoking role [{}] from user [{}]", command.role(), command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        user.revokeRole(command.role());
        userRepository.save(user);

        identityProviderPort.revokeRole(user.getExternalAuthId(), command.role());
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("Role [{}] revoked from user [{}] successfully", command.role(), command.userId());
    }
}