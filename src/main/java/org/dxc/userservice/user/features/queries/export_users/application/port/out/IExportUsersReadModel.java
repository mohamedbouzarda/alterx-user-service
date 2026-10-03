package org.dxc.userservice.user.features.queries.export_users.application.port.out;

import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;

import java.util.List;
import java.util.UUID;

/**
 * Output port — read model for the ExportUsers use case.
 * Implemented by {@code ExportUsersJpaAdapter}.
 */
public interface IExportUsersReadModel {
    List<IUserSummaryProjection> findByIds(List<UUID> ids);
}
