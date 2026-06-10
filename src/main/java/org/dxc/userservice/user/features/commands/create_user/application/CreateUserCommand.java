package org.dxc.userservice.user.features.commands.create_user.application;

import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;

import java.util.UUID;

/**
 * Command carrying validated input for the CreateUser use case.
 *
 * <p>All fields are Value Objects — validation already happened at the
 * controller level when constructing them. The handler receives a
 * semantically valid command and focuses solely on orchestration.
 *
 * <p>{@code requesterId} is the UUID of the authenticated Admin performing
 * the action, extracted from the JWT subject claim. Used for audit purposes.
 *
 * <p>No temporary password is included — the identity provider creates the
 * account without credentials and sends a {@code VERIFY_EMAIL + UPDATE_PASSWORD}
 * email so the user sets their own password on first access.
 */
public record CreateUserCommand(
        UUID requesterId,
        FirstName firstName,
        LastName lastName,
        Email email,
        PhoneNumber phone,
        Birthday birthday
) {
}
