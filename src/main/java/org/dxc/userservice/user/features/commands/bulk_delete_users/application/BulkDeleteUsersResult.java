package org.dxc.userservice.user.features.commands.bulk_delete_users.application;

import org.dxc.userservice.user.features.commands.bulk_delete_users.application.port.in.IBulkDeleteUsersHandler;

import java.util.List;
import java.util.UUID;

/**
 * Result returned by {@link IBulkDeleteUsersHandler} after a bulk delete.
 *
 * <p>The operation is best-effort: every user ID is attempted independently.
 * {@code succeeded.size() + failed.size() == total} always holds.
 *
 * @param total     total number of user IDs submitted for deletion
 * @param succeeded UUIDs of users soft-deleted successfully, in request order
 * @param failed    one {@link BulkDeleteFailure} per ID that could not be
 *                  deleted, in request order
 */
public record BulkDeleteUsersResult(
        int                     total,
        List<UUID>              succeeded,
        List<BulkDeleteFailure> failed
) {

    /**
     * Describes a user that could not be deleted.
     *
     * @param userId the ID that failed
     * @param reason human-readable explanation (not found, already DELETED, etc.)
     */
    public record BulkDeleteFailure(
            UUID   userId,
            String reason
    ) {}
}
