package org.dxc.userservice.user.features.commands.import_users.application;

/**
 * One parsed row from an import file.
 *
 * <p>All fields are raw strings — no Value Objects, no domain validation.
 * The handler constructs Value Objects from these strings when building
 * the per-row {@code CreateUserCommand}; any domain invariant violation
 * is caught there and recorded as an {@link ImportRowFailure}.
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
        String birthday
) {
}
