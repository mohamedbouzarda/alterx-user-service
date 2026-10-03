package org.dxc.userservice.user.features.queries.export_users.application.port.in;

import org.dxc.userservice.shared.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.export_users.application.ExportUsersQuery;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;

import java.util.List;

/**
 * Input port for the ExportUsers use case.
 */
public interface IExportUsersHandler extends IQueryHandler<List<UserExportRow>, ExportUsersQuery> {
}
