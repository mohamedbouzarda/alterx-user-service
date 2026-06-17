package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.user.application.UserCreationService;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Handler for the CreateUser use case.
 *
 * <p>Delegates orchestration to {@link UserCreationService}.
 * Transaction is provided by {@code TransactionalDecoratorProcessor}.
 *
 * <h3>No Spring annotations</h3>
 * <p>Registered as a bean by {@code ApplicationLayerScannerConfig} via
 * {@code IReturnCommandHandler}.
 */
public class CreateUserHandler implements ICreateUserHandler {

    private static final Logger log = LoggerFactory.getLogger(CreateUserHandler.class);

    private final UserCreationService creationService;

    public CreateUserHandler(UserCreationService creationService) {
        this.creationService = creationService;
    }

    @Override
    public UUID handle(CreateUserCommand command) {
        log.info("Creating user with email [{}]", command.email().value());

        UUID userId = creationService.createUser(
                command.firstName(),
                command.lastName(),
                command.email(),
                command.phone(),
                command.birthday()
        );

        log.info("User [{}] created successfully", userId);
        return userId;
    }
}
