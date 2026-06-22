package org.dxc.userservice.user.features.commands.import_users.application;

import java.util.List;

/**
 * Command carrying the already-parsed rows for the ImportUsers use case.
 *
 * <p>Parsing (CSV / JSON → {@link UserImportRow}) happens in the adapter layer
 * (controller + file parsers) before this command is built.  The handler therefore
 * receives clean, format-agnostic data and never depends on Spring's
 * {@code MultipartFile} or any file-parsing library.
 *
 * @param rows parsed rows — one per user to create, already stripped of
 *             the file header; order is preserved from the source file
 */
public record ImportUsersCommand(List<UserImportRow> rows) {

    /**
     * One parsed row from an import file.
     *
     * <p>All fields are raw strings — no Value Objects, no domain validation.
     * The handler constructs Value Objects from these strings when building
     * the per-row user; any domain invariant violation is caught there and
     * recorded as an {@link ImportUsersResult.ImportRowFailure}.
     *
     * @param rowIndex  1-based position of this row in the source file
     *                  (header = row 0 for CSV; element index + 1 for JSON)
     * @param firstName raw first name
     * @param lastName  raw last name
     * @param email     raw email address
     * @param phone     raw phone number (E.164 expected)
     * @param birthday  raw date of birth — ISO-8601 {@code yyyy-MM-dd} expected
     */
    public record UserImportRow(
            int    rowIndex,
            String firstName,
            String lastName,
            String email,
            String phone,
            String birthday,
            String teamId
    ) {}
}
