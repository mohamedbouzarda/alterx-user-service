package org.dxc.userservice.user.features.queries.get_deleted_users.application;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record DeletedUserResponse(
        UUID id,
        String externalAuthId,
        String firstName,
        String lastName,
        String email,
        String phone,
        UserStatus status,
        Instant createdAt,
        UUID teamId,
        Instant deletedAt,
        String imageUrl,
        Set<UserRole> roles
) {}
