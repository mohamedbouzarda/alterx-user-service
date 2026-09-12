package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Email;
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
 *   <li>If the email changes, enforce cross-user uniqueness (409 otherwise)</li>
 *   <li>Apply profile changes via {@code updateProfile()} — raises UserUpdatedEvent</li>
 *   <li>Persist the updated aggregate</li>
 *   <li>Sync name/email changes to the identity provider; on an email change,
 *       mark it unverified and send a verification email</li>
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

        Email newEmail = resolveEmailChange(command, user);

        UUID campusId = null;
        if (command.teamId() != null) {
            TeamHierarchyResponse hierarchy = teamService.getTeamHierarchy(command.teamId().value().toString())
                    .orElseThrow(() -> new ResourceNotFoundException("Team", command.teamId().value()));
            campusId = hierarchy.campusId();
        }

        // Apply changes — only non-null fields are updated
        boolean emailChanged = user.updateProfile(
                command.firstName(),
                command.lastName(),
                newEmail,
                command.phone(),
                command.birthday(),
                command.teamId()
        );

        userRepository.save(user);

        // Sync name/email to identity provider when they changed
        boolean nameChanged = command.firstName() != null || command.lastName() != null;
        if (nameChanged || emailChanged) {
            identityProviderPort.updateProfile(
                    user.getExternalAuthId(),
                    nameChanged ? user.getFirstName() : null,
                    nameChanged ? user.getLastName() : null,
                    emailChanged ? newEmail : null
            );
        }

        if (emailChanged) {
            identityProviderPort.sendEmailVerification(user.getExternalAuthId());
        }

        if (campusId != null)
            identityProviderPort.setCampusAttribute(user.getExternalAuthId(), campusId);

        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("User [{}] updated successfully", command.userId());
    }

    /**
     * Returns the requested new email only if it actually differs from the
     * current one, after enforcing cross-user uniqueness. Returns {@code null}
     * when the email is not being changed.
     */
    private Email resolveEmailChange(UpdateUserCommand command, User user) {
        Email requested = command.email();
        if (requested == null || requested.equals(user.getEmail())) {
            return null;
        }
        if (userRepository.existsByEmail(requested)) {
            throw new DuplicateResourceException("User", requested.value());
        }
        return requested;
    }
}
