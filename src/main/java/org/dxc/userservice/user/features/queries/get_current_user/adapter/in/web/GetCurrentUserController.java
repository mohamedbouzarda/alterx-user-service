package org.dxc.userservice.user.features.queries.get_current_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.dxc.userservice.user.features.queries.get_current_user.application.GetCurrentUserQuery;
import org.dxc.userservice.user.features.queries.get_current_user.application.dto.CurrentUserResponse;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.in.IGetCurrentUserHandler;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * REST controller for the authenticated user's profile summary.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class GetCurrentUserController {

    private final IGetCurrentUserHandler handler;

    public GetCurrentUserController(IGetCurrentUserHandler handler) {
        this.handler = handler;
    }

    @Operation(
            summary = "Get the current user",
            description = "Returns the safe profile and validated role context for the authenticated caller."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current user found"),
            @ApiResponse(responseCode = "401", description = "Missing or invalid bearer token"),
            @ApiResponse(responseCode = "404", description = "No local user matches the authenticated subject")
    })
    @GetMapping("/me")
    public ResponseEntity<CurrentUserResponse> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(handler.handle(new GetCurrentUserQuery(
                jwt.getSubject(),
                extractAlterxRoles(jwt)
        )));
    }

    private Set<UserRole> extractAlterxRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return Set.of();
        }

        return roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .flatMap(role -> List.of(UserRole.values()).stream()
                        .filter(knownRole -> knownRole.name().equals(role)))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
}
