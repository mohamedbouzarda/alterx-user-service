package org.dxc.userservice.user.features.commands.update_user.adapter.in.web;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.time.LocalDate;
import java.util.UUID;

/**
 * HTTP request body for PUT /api/v1/users/{id}.
 *
 * <p>All fields are optional — null means "no change".
 * At least one field should be non-null (validated at controller level).
 * Changing {@code email} triggers identity-provider re-verification.
 */
public record UpdateUserRequest(

        @Size(max = DomainConstraints.FIRST_NAME_MAX_LENGTH,
                message = "First name must not exceed "
                        + DomainConstraints.FIRST_NAME_MAX_LENGTH + " characters.")
        String firstName,

        @Size(max = DomainConstraints.LAST_NAME_MAX_LENGTH,
                message = "Last name must not exceed "
                        + DomainConstraints.LAST_NAME_MAX_LENGTH + " characters.")
        String lastName,

        @jakarta.validation.constraints.Email(message = "Email must be a valid address.")
        @Size(max = DomainConstraints.EMAIL_MAX_LENGTH,
                message = "Email must not exceed "
                        + DomainConstraints.EMAIL_MAX_LENGTH + " characters.")
        String email,

        @Size(max = DomainConstraints.PHONE_MAX_LENGTH,
                message = "Phone number must not exceed "
                        + DomainConstraints.PHONE_MAX_LENGTH + " characters.")
        String phone,

        @Past(message = "Birthday must be in the past.")
        LocalDate birthday,

        UUID teamId
) {
}