package org.dxc.userservice.user.features.commands.import_users.application;

import java.util.List;
import java.util.UUID;

/**
 * Command carrying the already-parsed rows for the ImportUsers use case.
 *
 * <p>Parsing (CSV / JSON → {@link UserImportRow}) happens in the adapter layer
 * (controller + file parsers) before this command is built.  The handler therefore
 * receives clean, format-agnostic data and never depends on Spring's
 * {@code MultipartFile} or any file-parsing library.
 *
 * @param requesterId UUID of the authenticated Admin performing the import,
 *                    extracted from the JWT subject claim (audit trail)
 * @param rows        parsed rows — one per user to create, already stripped of
 *                    the file header; order is preserved from the source file
 */
public record ImportUsersCommand(
        UUID               requesterId,
        List<UserImportRow> rows
) {
}
