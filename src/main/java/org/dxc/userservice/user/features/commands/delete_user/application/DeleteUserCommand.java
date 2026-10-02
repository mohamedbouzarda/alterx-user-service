package org.dxc.userservice.user.features.commands.delete_user.application;

import java.util.UUID;

/**
 * @param userId   the internal UUID of the user to delete
 * @param callerId the authenticated caller's own internal UUID, resolved by
 *                 the controller — {@code DeleteUserHandler} rejects the
 *                 request when {@code userId} equals {@code callerId}, so an
 *                 admin can never delete their own account. May be
 *                 {@code null} in the rare case the caller couldn't be
 *                 resolved, in which case the guard does not trigger.
 */
public record DeleteUserCommand(UUID userId, UUID callerId) {}
