package org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.out;

import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface IGetUsersByTeamIdsReadModel {
    Page<IUserSummaryProjection> findByTeamIds(List<UUID> teamIds, UserRole role, PageQuery pageQuery);
}
