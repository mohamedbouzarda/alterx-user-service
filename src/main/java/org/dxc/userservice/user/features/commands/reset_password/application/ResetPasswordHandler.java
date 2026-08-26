package org.dxc.userservice.user.features.commands.reset_password.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.reset_password.application.port.in.IResetPasswordHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the ResetPassword use case.
 *
 * <h3>Orchestration sequence</h3>
 * <ol>
 *   <li>Load the User aggregate — fail if not found</li>
 *   <li>Delegate to {@link User#requestPasswordReset()} — domain enforces ACTIVE guard
 *       and raises {@link org.dxc.userservice.user.domain.events.PasswordResetRequestedEvent}</li>
 *   <li>Publish domain events to the Outbox</li>
 * </ol>
 *
 * <p>The identity provider is not called here.
 * {@code PasswordResetRequestedEvent} flows through Outbox → Kafka →
 * {@code UserLifecycleKafkaConsumer} → {@code SendAccountSetupEmailHandler}.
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

        user.requestPasswordReset();

        // no save() — requestPasswordReset() raises an event only, it mutates no aggregate state
        eventPublisher.publishAll(user.pullDomainEvents());

        log.info("PasswordResetRequestedEvent published for user [{}]", user.getId());
    }
}
