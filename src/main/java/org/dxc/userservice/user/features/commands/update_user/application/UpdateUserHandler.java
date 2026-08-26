package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.update_user.application.port.in.IUpdateUserHandler;

import java.util.UUID;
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

    private final IUserRepository       userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher       eventPublisher;
    private final ITeamService          teamService;

    public UpdateUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher,
                             ITeamService teamService) {
        this.userRepository       = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher       = eventPublisher;
        this.teamService          = teamService;
    }

    @Override
    public void handle(UpdateUserCommand command) {
        log.info("Updating user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        UUID campusId = null;
        if (command.teamId() != null) {
            TeamHierarchyResponse hierarchy = teamService.getTeamHierarchy(command.teamId().value().toString())
                    .orElseThrow(() -> new ResourceNotFoundException("Team", command.teamId().value()));
            campusId = hierarchy.campusId();
        }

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

        if (campusId != null)
            identityProviderPort.setCampusAttribute(user.getExternalAuthId(), campusId);

        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] updated successfully", command.userId());
    }
}