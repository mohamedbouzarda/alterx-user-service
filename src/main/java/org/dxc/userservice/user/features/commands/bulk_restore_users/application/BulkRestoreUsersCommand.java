package org.dxc.userservice.user.features.commands.bulk_restore_users.application;

import java.util.List;
import java.util.UUID;

/**
 * @param userIds internal UUIDs of the soft-deleted users to restore, in the
 *                order they will be processed; order is preserved in
 *                {@link BulkRestoreUsersResult#succeeded()} / {@code failed()}
 */
public record BulkRestoreUsersCommand(List<UUID> userIds) {}
