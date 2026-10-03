package org.dxc.userservice.user.features.commands.bulk_restore_users.application;

import org.dxc.userservice.user.features.commands.bulk_restore_users.application.port.in.IBulkRestoreUsersHandler;

import java.util.List;
import java.util.UUID;

/**
 * Result returned by {@link IBulkRestoreUsersHandler} after a bulk restore.
 *
 * <p>The operation is best-effort: every user ID is attempted independently.
 * {@code succeeded.size() + failed.size() == total} always holds.
 *
 * @param total     total number of user IDs submitted for restoration
 * @param succeeded UUIDs of users restored successfully, in request order
 * @param failed    one {@link BulkRestoreFailure} per ID that could not be
 *                  restored, in request order
 */
public record BulkRestoreUsersResult(
        int                      total,
        List<UUID>               succeeded,
        List<BulkRestoreFailure> failed
) {

    /**
     * Describes a user that could not be restored.
     *
     * @param userId the ID that failed
     * @param reason human-readable explanation (not found among deleted users, etc.)
     */
    public record BulkRestoreFailure(
            UUID   userId,
            String reason
    ) {}
}
