package org.dxc.userservice.user.features.queries.export_users.application.dto;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;

import java.util.Set;
import java.util.UUID;

/**
 * One row of the Export Users output — format-agnostic (CSV, or any future
 * format) so the application layer never depends on a wire format.
 *
 * @param teamName resolved organization/network name, or {@code null} when
 *                 the user has no team or org-service could not be reached
 *                 (see {@code ITeamService}'s null-safe fallback contract)
 */
public record UserExportRow(
        UUID          id,
        String        firstName,
        String        lastName,
        String        email,
        String        phone,
        UserStatus    status,
        String        teamName,
        Set<UserRole> roles
) {}
