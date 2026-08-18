package org.dxc.userservice.user.features.queries.get_user_access_context.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.GetUserAccessContextQuery;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.in.IGetUserAccessContextHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Internal endpoint — called only by other microservices (currently
 * change-service, for team lead assignment validation), never by an
 * end-user client. Authorization is the realm role
 * {@code USER-SERVICE-INTERNAL-CALLER}, same mechanism as other
 * internal endpoints (see ARCHITECTURE_REVIEW_FINAL.md).
 *
 * <p>Mapped at {@code /users/{id}/access-context} — without the
 * {@code /api/v1} prefix used elsewhere in this service — to match
 * change-service's existing {@code UserServiceOpenfeignClient}, which
 * is out of scope for this change.
 */
@Tag(name = "Users (internal)", description = "Service-to-service user queries")
@RestController
@RequestMapping("/users")
public class GetUserAccessContextController {

    private final IGetUserAccessContextHandler handler;

    public GetUserAccessContextController(IGetUserAccessContextHandler handler) {
        this.handler = handler;
    }

    @Operation(summary = "Get a user's access context",
            description = "Returns minimal identity and authorization facts (id, active, roles). " +
                    "Internal endpoint — called by change-service using a client_credentials token " +
                    "whose service-account holds the 'USER-SERVICE-INTERNAL-CALLER' realm role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "404", description = "User not found"),
            @ApiResponse(responseCode = "403", description = "Forbidden — 'USER-SERVICE-INTERNAL-CALLER' role required")
    })
    @GetMapping("/{id}/access-context")
    @PreAuthorize("hasRole('USER-SERVICE-INTERNAL-CALLER')")
    public ResponseEntity<UserAccessContextResponse> getAccessContext(@PathVariable UUID id) {
        return handler.handle(new GetUserAccessContextQuery(id))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
