package org.dxc.userservice.user.features.commands.set_profile_picture.application;

import java.util.UUID;

/**
 * @param userId               target user whose picture is being set
 * @param callerExternalAuthId identity-provider subject of the authenticated caller
 * @param filename             original uploaded filename
 * @param content              raw image bytes
 */
public record SetProfilePictureCommand(
        UUID userId,
        String callerExternalAuthId,
        String filename,
        byte[] content
) {
}
