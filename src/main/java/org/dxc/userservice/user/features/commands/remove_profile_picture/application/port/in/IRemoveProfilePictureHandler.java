package org.dxc.userservice.user.features.commands.remove_profile_picture.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.remove_profile_picture.application.RemoveProfilePictureCommand;

/**
 * Input port for the RemoveProfilePicture use case (self-service).
 */
public interface IRemoveProfilePictureHandler extends IVoidCommandHandler<RemoveProfilePictureCommand> {
}
