package org.dxc.userservice.user.features.commands.import_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.commands.import_users.adapter.in.parser.IUserFileParser;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult;
import org.dxc.userservice.user.features.commands.import_users.application.UserImportRow;
import org.dxc.userservice.user.features.commands.import_users.application.port.in.IImportUsersHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * REST controller for the ImportUsers use case.
 *
 * <h3>Responsibilities</h3>
 * <ol>
 *   <li>Wrap the uploaded file in an {@link ImportUsersRequest} and call
 *       {@link ImportUsersRequest#validate()} — null / empty / size guard.</li>
 *   <li>Select the right {@link IUserFileParser} via the Strategy Pattern:
 *       all parser beans are injected as a list and the one whose
 *       {@code supports(fileName)} returns {@code true} is used.
 *       Unknown formats are rejected with 400.</li>
 *   <li>Guard the row count against the configured limit.</li>
 *   <li>Build the {@link ImportUsersCommand} (parsed rows + requester id)
 *       and dispatch to {@link IImportUsersHandler}.</li>
 *   <li>Return 200 OK with the {@link ImportUsersResult} body — the result
 *       always reflects the full outcome (succeeded + failed rows), so 200
 *       is appropriate even when some rows failed.</li>
 * </ol>
 *
 * <p>Only ADMINs may call this endpoint — enforced by {@code @RolesAllowed("ADMIN")}.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class ImportUsersController {

    private final IImportUsersHandler    handler;
    private final List<IUserFileParser>  parsers;

    @Value("${user-import.max-rows:500}")
    private int maxRows;

    public ImportUsersController(IImportUsersHandler   handler,
                                  List<IUserFileParser> parsers) {
        this.handler = handler;
        this.parsers = parsers;
    }

    @Operation(
            summary     = "Bulk import users from a CSV or JSON file",
            description = "Uploads a .csv or .json file and creates one user per row. "
                        + "Processing is best-effort: a failure on one row is recorded in "
                        + "the response and does not prevent other rows from being processed. "
                        + "Each user receives a VERIFY_EMAIL + UPDATE_PASSWORD setup email. "
                        + "Restricted to the ADMIN role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Import finished — inspect succeeded / failed lists in the body"),
            @ApiResponse(responseCode = "400",
                    description = "File is null/empty/too large, unsupported format, "
                                + "malformed structure, or row-count limit exceeded"),
            @ApiResponse(responseCode = "403",
                    description = "Forbidden — ADMIN role required")
    })
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RolesAllowed("ADMIN")
    public ResponseEntity<ImportUsersResult> importUsers(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) throws IOException {

        // ── 1. File-level validation ───────────────────────────────────────────
        ImportUsersRequest request = new ImportUsersRequest(file);
        request.validate();

        String fileName = resolveFileName(file);

        // ── 2. Parser selection (Strategy Pattern) ────────────────────────────
        IUserFileParser parser = parsers.stream()
                .filter(p -> p.supports(fileName))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Unsupported file format: \"" + fileName
                        + "\". Accepted formats: .csv, .json"));

        // ── 3. Parse ───────────────────────────────────────────────────────────
        List<UserImportRow> rows = parser.parse(file.getBytes());

        // ── 4. Row-count guard ─────────────────────────────────────────────────
        if (rows.size() > maxRows) {
            throw new BadRequestException(
                    "File exceeds the import row limit. Limit: " + maxRows
                    + ", found: " + rows.size() + " rows.");
        }

        // ── 5. Dispatch ────────────────────────────────────────────────────────
        UUID requesterId = UUID.fromString(jwt.getSubject());

        ImportUsersCommand command = new ImportUsersCommand(requesterId, rows);
        ImportUsersResult  result  = handler.handle(command);

        return ResponseEntity.ok(result);
    }

    // ── private helpers ───────────────────────────────────────────────────────

    private String resolveFileName(MultipartFile file) {
        String name = file.getOriginalFilename();
        return (name != null && !name.isBlank()) ? name : file.getName();
    }
}
