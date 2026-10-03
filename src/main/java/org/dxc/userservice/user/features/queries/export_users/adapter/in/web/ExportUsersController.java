package org.dxc.userservice.user.features.queries.export_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.queries.export_users.application.ExportUsersQuery;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;
import org.dxc.userservice.user.features.queries.export_users.application.port.in.IExportUsersHandler;
import org.dxc.userservice.user.features.queries.export_users.adapter.in.web.writer.UserCsvWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * REST controller for the ExportUsers use case.
 *
 * <h3>Responsibilities</h3>
 * <ol>
 *   <li>Bean-validate the request — non-empty {@code userIds} set.</li>
 *   <li>Guard the batch size against the configured limit, same shape as
 *       {@code BulkDeleteUsersController}'s / {@code ImportUsersController}'s guards —
 *       protects against an unbounded "select all" export.</li>
 *   <li>Dispatch to {@link IExportUsersHandler}, then serialize the rows to
 *       CSV via {@link UserCsvWriter} and return it as a file download.</li>
 * </ol>
 *
 * <p>Only ADMINs may call this endpoint — enforced by {@code @RolesAllowed("ADMIN")}.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class ExportUsersController {

    private static final DateTimeFormatter FILENAME_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(java.time.ZoneOffset.UTC);

    private final IExportUsersHandler handler;
    private final UserCsvWriter       csvWriter;

    @Value("${user-export.max-ids:1000}")
    private int maxIds;

    public ExportUsersController(IExportUsersHandler handler, UserCsvWriter csvWriter) {
        this.handler   = handler;
        this.csvWriter = csvWriter;
    }

    @Operation(
            summary     = "Export selected users as CSV",
            description = "Exports the given user IDs as a downloadable CSV file — name, email, "
                        + "organization/network, roles, and status. Users that no longer exist by "
                        + "the time this runs are silently skipped (best-effort, same as bulk delete). "
                        + "Restricted to the ADMIN role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "CSV file returned"),
            @ApiResponse(responseCode = "400",
                    description = "Empty userIds set, or the batch exceeds the configured limit"),
            @ApiResponse(responseCode = "403",
                    description = "Forbidden — ADMIN role required")
    })
    // No `produces` here: it would restrict every @ExceptionHandler's JSON error
    // body to this mapping's producible media types too, turning any thrown
    // exception (even a plain 400) into a bodyless 500. The success response
    // already declares its content type explicitly below.
    @PostMapping("/export")
    @RolesAllowed("ADMIN")
    public ResponseEntity<byte[]> exportUsers(@Valid @RequestBody ExportUsersRequest request) {
        if (request.userIds().size() > maxIds) {
            throw new BadRequestException(
                    "Export exceeds the limit. Limit: " + maxIds
                    + ", found: " + request.userIds().size() + " user IDs.");
        }

        List<UserExportRow> rows = handler.handle(new ExportUsersQuery(List.copyOf(request.userIds())));
        byte[] csv = csvWriter.write(rows);

        String filename = "users-export-" + FILENAME_TIMESTAMP.format(Instant.now()) + ".csv";

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(csv);
    }
}
