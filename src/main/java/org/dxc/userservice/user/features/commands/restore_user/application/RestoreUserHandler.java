package org.dxc.userservice.user.features.commands.restore_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.restore_user.application.port.in.IRestoreUserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class RestoreUserHandler implements IRestoreUserHandler {

    private static final Logger log = LoggerFactory.getLogger(RestoreUserHandler.class);

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;

    public RestoreUserHandler(IUserRepository userRepository,
                              IIdentityProviderPort identityProviderPort) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
    }

    @Override
    public void handle(RestoreUserCommand command) {
        log.info("Restoring user [{}]", command.userId());

        User user = userRepository.findDeletedById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Deleted user", command.userId()));

        user.restore();
        userRepository.save(user);
        identityProviderPort.enableUser(user.getExternalAuthId());

        log.info("User [{}] restored successfully", command.userId());
    }
}
