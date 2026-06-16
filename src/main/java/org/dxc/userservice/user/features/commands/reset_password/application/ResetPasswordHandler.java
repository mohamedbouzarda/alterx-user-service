package org.dxc.userservice.user.features.commands.reset_password.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.events.PasswordResetRequestedEvent;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.reset_password.application.port.in.IResetPasswordHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;

/**
 * Handler for the ResetPassword use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Verify the account is ACTIVE — no reset on inactive accounts</li>
 *   <li>Publish {@link PasswordResetRequestedEvent} to the Outbox</li>
 * </ol>
 *
 * <p>The identity provider is no longer called directly here.
 * {@code PasswordResetRequestedEvent} flows through Outbox → Kafka →
 * {@code UserLifecycleKafkaConsumer} → {@code SendPasswordResetEmailHandler},
 * which sends a Keycloak {@code UPDATE_PASSWORD} action email to the user.
 */
public class ResetPasswordHandler implements IResetPasswordHandler {

    private static final Logger log = LoggerFactory.getLogger(ResetPasswordHandler.class);

    private final IUserRepository userRepository;
    private final IEventPublisher eventPublisher;

    public ResetPasswordHandler(IUserRepository userRepository, IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void handle(ResetPasswordCommand command) {
        log.info("Password reset requested for user [{}]", command.userId());

        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        if (!user.isActive()) {
            throw new InvalidEntityStateTransitionException(
                    "Cannot reset password for user [" + command.userId() + "] " +
                    "with status [" + user.getStatus() + "]. Only ACTIVE users are eligible.");
        }

        eventPublisher.publishAll(List.of(
                new PasswordResetRequestedEvent(user.getId(), user.getExternalAuthId(), Instant.now())
        ));

        log.info("PasswordResetRequestedEvent published for user [{}]", user.getId());
    }
}
