package org.dxc.userservice.user.features.commands.remove_profile_picture.application;

import java.util.UUID;

/**
 * @param userId               target user whose picture is being removed
 * @param callerExternalAuthId identity-provider subject of the authenticated caller
 */
public record RemoveProfilePictureCommand(UUID userId, String callerExternalAuthId) {
}
