package org.dxc.userservice.user.features.commands.reset_password.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.adapter.out.identity.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.reset_password.application.port.in.IResetPasswordHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Handler for the ResetPassword use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Verify the account is ACTIVE — no reset on inactive accounts</li>
 *   <li>Generate a new temporary password</li>
 *   <li>Send the new password to the identity provider</li>
 * </ol>
 *
 * <p>No domain event is raised — password reset is a purely technical
 * operation with no business significance in the domain model.
 * No DB change either — the password lives only in the identity provider.
 */
public class ResetPasswordHandler implements IResetPasswordHandler {

    private static final Logger log = LoggerFactory.getLogger(ResetPasswordHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;

    public ResetPasswordHandler(IUserRepository userRepository,
                                IIdentityProviderPort identityProviderPort) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
    }

    @Override
    public void handle(ResetPasswordCommand command) {
        log.info("Resetting password for user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        // Only ACTIVE users can have their password reset
        if (!user.isActive()) {
            throw new InvalidEntityStateTransitionException(
                    "Cannot reset password for user [" + command.userId() + "] " +
                    "with status [" + user.getStatus() + "]. Only ACTIVE users are eligible.");
        }

        String newTemporaryPassword = UUID.randomUUID().toString();

        identityProviderPort.resetPassword(user.getExternalAuthId(), newTemporaryPassword);

        log.info("Password reset successfully for user [{}]", command.userId());
    }
}