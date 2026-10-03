package org.dxc.userservice.user.features.commands.bulk_restore_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.BulkRestoreUsersCommand;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.BulkRestoreUsersResult;
import org.dxc.userservice.user.features.commands.bulk_restore_users.application.port.in.IBulkRestoreUsersHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for the BulkRestoreUsers use case.
 *
 * <h3>Responsibilities</h3>
 * <ol>
 *   <li>Bean-validate the request — non-empty {@code userIds} set.</li>
 *   <li>Guard the batch size against the configured limit, same shape as
 *       {@code BulkDeleteUsersController}'s guard.</li>
 *   <li>Build the {@link BulkRestoreUsersCommand} and dispatch to {@link IBulkRestoreUsersHandler}.</li>
 *   <li>Return 200 OK with the {@link BulkRestoreUsersResult} body — the result
 *       always reflects the full outcome (succeeded + failed users), so 200
 *       is appropriate even when some restorations failed.</li>
 * </ol>
 *
 * <p>Only ADMINs may call this endpoint — enforced by {@code @RolesAllowed("ADMIN")}.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class BulkRestoreUsersController {

    private final IBulkRestoreUsersHandler handler;

    @Value("${user-bulk-restore.max-ids:200}")
    private int maxIds;

    public BulkRestoreUsersController(IBulkRestoreUsersHandler handler) {
        this.handler = handler;
    }

    @Operation(
            summary     = "Bulk restore users",
            description = "Restores multiple soft-deleted users in one request instead of calling "
                        + "PUT /api/v1/users/{id}/restore once per user. Processing is best-effort: "
                        + "a failure on one user (not found among deleted users) is recorded in "
                        + "the response and does not prevent the others from being restored. "
                        + "Restricted to the ADMIN role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Bulk restore finished — inspect succeeded / failed lists in the body"),
            @ApiResponse(responseCode = "400",
                    description = "Empty userIds set, or the batch exceeds the configured limit"),
            @ApiResponse(responseCode = "403",
                    description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/bulk-restore")
    @RolesAllowed("ADMIN")
    public ResponseEntity<BulkRestoreUsersResult> bulkRestoreUsers(
            @Valid @RequestBody BulkRestoreUsersRequest request) {

        if (request.userIds().size() > maxIds) {
            throw new BadRequestException(
                    "Bulk restore exceeds the limit. Limit: " + maxIds
                    + ", found: " + request.userIds().size() + " user IDs.");
        }

        BulkRestoreUsersCommand command = new BulkRestoreUsersCommand(List.copyOf(request.userIds()));
        BulkRestoreUsersResult  result  = handler.handle(command);

        return ResponseEntity.ok(result);
    }
}
