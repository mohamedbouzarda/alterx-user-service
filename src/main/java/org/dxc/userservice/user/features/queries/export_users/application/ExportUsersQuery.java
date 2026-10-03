package org.dxc.userservice.user.features.queries.export_users.application;

import java.util.List;
import java.util.UUID;

/**
 * @param userIds internal UUIDs of the users to export, in the order the
 *                caller selected them; preserved in the output row order
 */
public record ExportUsersQuery(List<UUID> userIds) {}
