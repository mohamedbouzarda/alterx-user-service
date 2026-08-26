package org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.in;

import org.dxc.userservice.seedwork.application.ports.in.IQueryHandler;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.GetUserHierarchyQuery;
import org.dxc.userservice.user.features.queries.shared.dto.UserHierarchyResponse;

public interface IGetUserHierarchyHandler
        extends IQueryHandler<UserHierarchyResponse, GetUserHierarchyQuery> {}
