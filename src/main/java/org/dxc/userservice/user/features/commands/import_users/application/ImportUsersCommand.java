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
}
