package org.dxc.userservice.user.features.commands.set_profile_picture.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IVoidCommandHandler;
import org.dxc.userservice.user.features.commands.set_profile_picture.application.SetProfilePictureCommand;

/**
 * Input port for the SetProfilePicture use case (self-service).
 */
public interface ISetProfilePictureHandler extends IVoidCommandHandler<SetProfilePictureCommand> {
}
