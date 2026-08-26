package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.seedwork.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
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
 * <p>No Spring annotations — registered as a bean by {@code ApplicationLayerScannerConfig}
 * and wrapped in a transaction by {@code TransactionalDecoratorProcessor}.
 */
public class CreateUserHandler implements ICreateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(CreateUserHandler.class);

    private final IUserRepository       userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher       eventPublisher;
    private final ITeamService          teamService;

    public CreateUserHandler(IUserRepository userRepository,
                             IIdentityProviderPort identityProviderPort,
                             IEventPublisher eventPublisher,
                             ITeamService teamService) {
        this.userRepository       = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher       = eventPublisher;
        this.teamService          = teamService;
    }

    @Override
    public UUID handle(CreateUserCommand command) {
        log.info("Creating user with email [{}]", command.email().value());

        if (userRepository.existsByEmail(command.email()))
            throw new DuplicateResourceException("User", command.email().value());

        UUID campusId = null;
        if (command.teamId() != null) {
            TeamHierarchyResponse hierarchy = teamService.getTeamHierarchy(command.teamId().value().toString())
                    .orElseThrow(() -> new ResourceNotFoundException("Team", command.teamId().value()));
            campusId = hierarchy.campusId();
        }

        ExternalAuthId externalAuthId = identityProviderPort.createUser(
                command.firstName(), command.lastName(), command.email());

        User user = User.createUserBuilder()
                .firstName(command.firstName())
                .lastName(command.lastName())
                .email(command.email())
                .phone(command.phone())
                .birthday(command.birthday())
                .externalAuthId(externalAuthId)
                .teamId(command.teamId())
                .build();

        userRepository.save(user);
        eventPublisher.publishAll(user.pullDomainEvents());

        if (campusId != null)
            identityProviderPort.setCampusAttribute(externalAuthId, campusId);

        log.info("User [{}] created successfully", user.getId());
        return user.getId();
    }
}
