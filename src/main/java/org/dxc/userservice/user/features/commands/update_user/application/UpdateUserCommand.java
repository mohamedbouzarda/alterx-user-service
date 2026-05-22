package org.dxc.userservice.user.features.commands.update_user.application;

import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;

import java.util.UUID;

/**
 * Command carrying validated input for the UpdateUser use case.
 *
 * <p>All Value Object fields are nullable — null means "no change".
 * Only non-null fields are applied by the aggregate's {@code updateProfile()} method.
 * Email is intentionally excluded — it is immutable in v1.
 *
 * <p>{@code requesterId} is extracted from the JWT subject claim
 * and used for authorization and audit purposes.
 */
public record UpdateUserCommand(
        UUID userId,
        UUID requesterId,
        FirstName firstName,
        LastName lastName,
        PhoneNumber phone,
        Birthday birthday
) {
}