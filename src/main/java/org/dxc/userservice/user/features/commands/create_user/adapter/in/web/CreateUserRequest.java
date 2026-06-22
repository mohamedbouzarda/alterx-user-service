package org.dxc.userservice.user.features.commands.create_user.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.time.LocalDate;
import java.util.UUID;

/**
 * HTTP request body for POST /api/v1/users.
 *
 * <p>Bean Validation annotations provide a first layer of validation
 * at the web boundary (syntactic). The second layer (semantic) happens
 * inside Value Object factory methods in the domain.
 *
 * <p>Using {@code DomainConstraints} constants for {@code @Size} max values
 * ensures the web layer and domain layer are always aligned.
 */
public record CreateUserRequest(

        @NotBlank(message = "First name is required.")
        @Size(max = DomainConstraints.FIRST_NAME_MAX_LENGTH,
                message = "First name must not exceed "
                        + DomainConstraints.FIRST_NAME_MAX_LENGTH + " characters.")
        String firstName,

        @NotBlank(message = "Last name is required.")
        @Size(max = DomainConstraints.LAST_NAME_MAX_LENGTH,
                message = "Last name must not exceed "
                        + DomainConstraints.LAST_NAME_MAX_LENGTH + " characters.")
        String lastName,

        @NotBlank(message = "Email is required.")
        @Size(max = DomainConstraints.EMAIL_MAX_LENGTH,
                message = "Email must not exceed "
                        + DomainConstraints.EMAIL_MAX_LENGTH + " characters.")
        String email,

        @NotBlank(message = "Phone number is required.")
        @Size(max = DomainConstraints.PHONE_MAX_LENGTH,
                message = "Phone number must not exceed "
                        + DomainConstraints.PHONE_MAX_LENGTH + " characters.")
        String phone,

        @NotNull(message = "Birthday is required.")
        @Past(message = "Birthday must be in the past.")
        LocalDate birthday,

        UUID teamId
) {
}