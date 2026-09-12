package org.dxc.userservice.user.features.commands.remove_profile_picture.application;

import org.dxc.userservice.shared.application.exceptions.ForbiddenAccessException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IFileStorage;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.remove_profile_picture.application.port.in.IRemoveProfilePictureHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the RemoveProfilePicture use case.
 *
 * <p>Self-service: any authenticated user, but only on their own account.
 * Metadata-remove-then-storage-delete order. Idempotent — a user with no
 * picture set is a no-op.
 */
public class RemoveProfilePictureHandler implements IRemoveProfilePictureHandler {

    private static final Logger log = LoggerFactory.getLogger(RemoveProfilePictureHandler.class);

    private final IUserRepository userRepository;
    private final IFileStorage fileStorage;

    public RemoveProfilePictureHandler(IUserRepository userRepository, IFileStorage fileStorage) {
        this.userRepository = userRepository;
        this.fileStorage = fileStorage;
    }

    @Override
    public void handle(RemoveProfilePictureCommand command) {
        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        if (!user.getExternalAuthId().value().equals(command.callerExternalAuthId())) {
            throw new ForbiddenAccessException("remove profile picture", "User");
        }

        String storagePath = user.getProfilePicturePath();
        if (storagePath == null) {
            log.info("No profile picture to remove for user [{}] — no-op", command.userId());
            return;
        }

        user.removeProfilePicture();
        userRepository.save(user);
        fileStorage.delete(storagePath);

        log.info("Profile picture removed for user [{}]", command.userId());
    }
}
