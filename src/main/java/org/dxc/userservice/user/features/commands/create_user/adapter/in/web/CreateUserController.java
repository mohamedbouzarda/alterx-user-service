package org.dxc.userservice.user.features.commands.create_user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.dxc.userservice.user.domain.valueobjects.TeamId;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * REST controller for the CreateUser use case.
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
                    "The account is created without credentials — a VERIFY_EMAIL + UPDATE_PASSWORD " +
                    "email is sent automatically so the user sets their own password on first access. " +
                    "Restricted to ADMIN role."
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
            @Valid @RequestBody CreateUserRequest request) {

        CreateUserCommand command = new CreateUserCommand(
                FirstName.of(request.firstName()),
                LastName.of(request.lastName()),
                Email.of(request.email()),
                PhoneNumber.of(request.phone()),
                Birthday.of(request.birthday()),
                request.teamId() != null ? TeamId.of(request.teamId()) : null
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