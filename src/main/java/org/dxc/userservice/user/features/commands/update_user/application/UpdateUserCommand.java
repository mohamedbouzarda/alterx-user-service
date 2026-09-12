package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.domain.valueobjects.TeamId;

import java.util.UUID;

/**
 * Command carrying validated input for the UpdateUser use case.
 *
 * <p>All Value Object fields are nullable — null means "no change".
 * Only non-null fields are applied by the aggregate's {@code updateProfile()} method.
 * A non-null {@code email} triggers a cross-user uniqueness check and an
 * identity-provider re-verification flow in the handler.
 */
public record UpdateUserCommand(
        UUID userId,
        FirstName firstName,
        LastName lastName,
        Email email,
        PhoneNumber phone,
        Birthday birthday,
        TeamId teamId
) {
}