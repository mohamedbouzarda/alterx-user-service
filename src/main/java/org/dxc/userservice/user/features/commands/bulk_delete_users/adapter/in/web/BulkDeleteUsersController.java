package org.dxc.userservice.user.features.commands.bulk_delete_users.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.shared.application.exceptions.BadRequestException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersCommand;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.BulkDeleteUsersResult;
import org.dxc.userservice.user.features.commands.bulk_delete_users.application.port.in.IBulkDeleteUsersHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for the BulkDeleteUsers use case.
 *
 * <h3>Responsibilities</h3>
 * <ol>
 *   <li>Bean-validate the request — non-empty {@code userIds} set.</li>
 *   <li>Guard the batch size against the configured limit.</li>
 *   <li>Build the {@link BulkDeleteUsersCommand} and dispatch to {@link IBulkDeleteUsersHandler}.</li>
 *   <li>Return 200 OK with the {@link BulkDeleteUsersResult} body — the result
 *       always reflects the full outcome (succeeded + failed users), so 200
 *       is appropriate even when some deletions failed.</li>
 * </ol>
 *
 * <p>Only ADMINs may call this endpoint — enforced by {@code @RolesAllowed("ADMIN")}.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class BulkDeleteUsersController {

    private final IBulkDeleteUsersHandler handler;
    private final IUserRepository         userRepository;

    @Value("${user-bulk-delete.max-ids:200}")
    private int maxIds;

    public BulkDeleteUsersController(IBulkDeleteUsersHandler handler, IUserRepository userRepository) {
        this.handler = handler;
        this.userRepository = userRepository;
    }

    @Operation(
            summary     = "Bulk delete users",
            description = "Soft-deletes multiple users in one request instead of calling "
                        + "DELETE /api/v1/users/{id} once per user. Processing is best-effort: "
                        + "a failure on one user (not found, already DELETED) is recorded in "
                        + "the response and does not prevent the others from being deleted. "
                        + "Restricted to the ADMIN role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",
                    description = "Bulk delete finished — inspect succeeded / failed lists in the body"),
            @ApiResponse(responseCode = "400",
                    description = "Empty userIds set, or the batch exceeds the configured limit"),
            @ApiResponse(responseCode = "403",
                    description = "Forbidden — ADMIN role required")
    })
    @PostMapping("/bulk-delete")
    @RolesAllowed("ADMIN")
    public ResponseEntity<BulkDeleteUsersResult> bulkDeleteUsers(
            @Valid @RequestBody BulkDeleteUsersRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        if (request.userIds().size() > maxIds) {
            throw new BadRequestException(
                    "Bulk delete exceeds the limit. Limit: " + maxIds
                    + ", found: " + request.userIds().size() + " user IDs.");
        }

        // Backend safety net: the authenticated caller can never delete their
        // own account, even if the client somehow includes their own ID —
        // enforced again (per-ID) by BulkDeleteUsersHandler.
        UUID callerId = userRepository.findByExternalAuthId(jwt.getSubject()).map(User::getId).orElse(null);

        BulkDeleteUsersCommand command = new BulkDeleteUsersCommand(List.copyOf(request.userIds()), callerId);
        BulkDeleteUsersResult  result  = handler.handle(command);

        return ResponseEntity.ok(result);
    }
}
