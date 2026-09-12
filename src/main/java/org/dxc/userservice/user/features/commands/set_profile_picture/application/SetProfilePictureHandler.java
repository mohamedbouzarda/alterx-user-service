package org.dxc.userservice.user.features.commands.set_profile_picture.application;

import org.dxc.userservice.shared.application.exceptions.ForbiddenAccessException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.shared.application.ports.out.IFileStorage;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.set_profile_picture.application.port.in.ISetProfilePictureHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handler for the SetProfilePicture use case.
 *
 * <p>Self-service: any authenticated user, but only on their own account.
 * The caller's identity-provider subject must match the target user's.
 *
 * <h3>Orchestration</h3>
 * <ol>
 *   <li>Load the target user — 404 if not found</li>
 *   <li>Reject if the caller is not the owner — 403</li>
 *   <li>Upload the new image to object storage first (mirrors
 *       {@code AddAttachmentHandler} in alterx-change-service)</li>
 *   <li>Record the new storage key and persist</li>
 *   <li>Only once persisted, delete the previous object (if any)</li>
 * </ol>
 */
public class SetProfilePictureHandler implements ISetProfilePictureHandler {

    private static final Logger log = LoggerFactory.getLogger(SetProfilePictureHandler.class);

    private final IUserRepository userRepository;
    private final IFileStorage fileStorage;

    public SetProfilePictureHandler(IUserRepository userRepository, IFileStorage fileStorage) {
        this.userRepository = userRepository;
        this.fileStorage = fileStorage;
    }

    @Override
    public void handle(SetProfilePictureCommand command) {
        User user = userRepository.findById(command.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", command.userId()));

        if (!user.getExternalAuthId().value().equals(command.callerExternalAuthId())) {
            throw new ForbiddenAccessException("set profile picture", "User");
        }

        String previousStoragePath = user.getProfilePicturePath();

        String newStoragePath = fileStorage.upload(command.content(), command.filename());
        user.setProfilePicture(newStoragePath);
        userRepository.save(user);

        if (previousStoragePath != null) {
            fileStorage.delete(previousStoragePath);
        }

        log.info("Profile picture set for user [{}]", command.userId());
    }
}
