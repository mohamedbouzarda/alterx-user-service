package org.dxc.userservice.user.features.commands.bulk_delete_users.application;

import java.util.List;
import java.util.UUID;

/**
 * @param userIds  internal UUIDs of the users to delete, in the order they
 *                 will be processed; order is preserved in
 *                 {@link BulkDeleteUsersResult#succeeded()} / {@code failed()}
 * @param callerId the authenticated caller's own internal UUID, resolved by
 *                 the controller — {@link BulkDeleteUsersHandler} rejects
 *                 this ID out of the batch even if present, so an admin can
 *                 never delete their own account via bulk delete. May be
 *                 {@code null} in the rare case the caller couldn't be
 *                 resolved, in which case no ID is excluded on that basis.
 */
public record BulkDeleteUsersCommand(List<UUID> userIds, UUID callerId) {}
