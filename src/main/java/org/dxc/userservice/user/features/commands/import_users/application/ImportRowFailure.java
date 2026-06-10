package org.dxc.userservice.user.features.commands.import_users.application;

/**
 * Describes a row that could not be imported.
 *
 * <p>Included in {@link ImportUsersResult#failed()} so callers can identify
 * exactly which rows failed and why without aborting the rest of the import.
 *
 * @param rowIndex 1-based row position in the source file
 * @param reason   human-readable explanation (domain violation, duplicate email, etc.)
 */
public record ImportRowFailure(
        int    rowIndex,
        String reason
) {
}
