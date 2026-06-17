package org.dxc.userservice.user.features.commands.import_users.application;

import org.dxc.userservice.user.features.commands.import_users.application.port.in.IImportUsersHandler;

import java.util.List;
import java.util.UUID;

/**
 * Result returned by {@link IImportUsersHandler} after a bulk import.
 *
 * <p>The import is best-effort: every row is attempted independently.
 * {@code succeeded.size() + failed.size() == total} always holds.
 *
 * @param total     total number of rows submitted for import
 * @param succeeded internal UUIDs of users created successfully, in processing order
 * @param failed    one {@link ImportRowFailure} per row that could not be imported,
 *                  in file order
 */
public record ImportUsersResult(
        int                    total,
        List<UUID>             succeeded,
        List<ImportRowFailure> failed
) {

    /**
     * Describes a row that could not be imported.
     *
     * @param rowIndex 1-based row position in the source file
     * @param reason   human-readable explanation (domain violation, duplicate email, etc.)
     */
    public record ImportRowFailure(
            int    rowIndex,
            String reason
    ) {}
}
