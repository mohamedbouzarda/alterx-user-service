package org.dxc.userservice.user.features.commands.bulk_delete_users.adapter.in.web;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;
import java.util.UUID;

/**
 * HTTP request body for POST /api/v1/users/bulk-delete.
 *
 * <p>{@code Set} rather than {@code List} — de-duplicates accidental repeated
 * IDs from the caller before they ever reach the handler.
 */
public record BulkDeleteUsersRequest(
        @NotEmpty(message = "At least one user ID is required.")
        Set<UUID> userIds
) {}
