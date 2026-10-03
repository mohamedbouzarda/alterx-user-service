package org.dxc.userservice.user.features.queries.export_users.adapter.in.web;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;
import java.util.UUID;

/**
 * HTTP request body for POST /api/v1/users/export.
 *
 * <p>{@code Set} rather than {@code List} — de-duplicates accidental repeated
 * IDs from the caller before they ever reach the handler, same as
 * {@code BulkDeleteUsersRequest}.
 */
public record ExportUsersRequest(
        @NotEmpty(message = "At least one user ID is required.")
        Set<UUID> userIds
) {}
