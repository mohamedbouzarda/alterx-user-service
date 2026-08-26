package org.dxc.userservice.user.features.commands.import_users.adapter.in.parser;

import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;

import java.util.List;

/**
 * Strategy interface for parsing an import file into a flat list of rows.
 *
 * <p>Each implementation handles one file format (CSV, JSON, …).
 * The controller collects all registered {@code IUserFileParser} beans and
 * delegates to the one whose {@link #supports(String)} returns {@code true}
 * for the uploaded filename.
 *
 * <p>Implementations live in the adapter layer and may use Spring
 * infrastructure (Jackson, etc.) — they must not appear in the application layer.
 */
public interface IUserFileParser {

    /**
     * Returns {@code true} if this parser can handle the given filename.
     * Typically, checks the file extension (case-insensitive).
     *
     * @param fileName original filename of the uploaded file (never {@code null})
     */
    boolean supports(String fileName);

    /**
     * Parses {@code content} into an ordered list of {@link UserImportRow}s.
     * Row indices are 1-based; the header row (if any) is consumed internally
     * and does not appear in the result.
     *
     * @param content raw bytes of the uploaded file (UTF-8)
     * @return non-null, possibly empty list of rows
     * @throws org.dxc.userservice.seedwork.application.exceptions.BadRequestException
     *         if the file structure is invalid (wrong header, malformed JSON, etc.)
     */
    List<UserImportRow> parse(byte[] content);
}
