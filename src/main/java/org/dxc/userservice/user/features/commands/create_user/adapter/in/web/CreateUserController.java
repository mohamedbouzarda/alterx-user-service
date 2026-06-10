package org.dxc.userservice.user.features.commands.create_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * REST controller for the CreateUser use case.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Deserialize and validate the HTTP request body</li>
 *   <li>Extract the requester identity from the JWT</li>
 *   <li>Map raw strings to Value Objects (triggers domain validation)</li>
 *   <li>Build and dispatch the {@link CreateUserCommand}</li>
 *   <li>Return 201 Created with a Location header pointing to the new resource</li>
 * </ul>
 *
 * <p>Only ADMINs can create users — enforced by {@code @RolesAllowed("ADMIN")}.
 */
@Tag(name = "Users", description = "User management operations")
@RestController
@RequestMapping("/api/v1/users")
public class CreateUserController {

    private final ICreateUserHandler handler;

    public CreateUserController(ICreateUserHandler handler) {
        this.handler = handler;
    }

    public record ResponseBody(String userId) {}

    @Operation(
            summary = "Create a new user",
            description = "Creates a new user account in the system and the identity provider. " +
                    "A temporary password is generated and set in Keycloak — " +
                    "the user must change it on first login. Restricted to ADMIN role."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created successfully — Location header contains the new user URI"),
            @ApiResponse(responseCode = "400", description = "Invalid request body — validation failed"),
            @ApiResponse(responseCode = "409", description = "A user with this email already exists"),
            @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN role required")
    })
    @PostMapping
    @RolesAllowed("ADMIN")
    public ResponseEntity<ResponseBody> createUser(
            @Valid @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        UUID requesterId = UUID.fromString(jwt.getSubject());

        CreateUserCommand command = new CreateUserCommand(
                requesterId,
                FirstName.of(request.firstName()),
                LastName.of(request.lastName()),
                Email.of(request.email()),
                PhoneNumber.of(request.phone()),
                Birthday.of(request.birthday()),
                UUID.randomUUID().toString() // temporary password — never from client
        );

        UUID createdId = handler.handle(command);

        return ResponseEntity
                .created(ServletUriComponentsBuilder
                        .fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(createdId)
                        .toUri())
                .body(new ResponseBody(createdId.toString()));
    }
}