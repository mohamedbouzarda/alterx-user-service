package org.dxc.userservice.user.features.queries.get_users_by_team_ids.application;

import org.dxc.userservice.seedwork.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;

import java.util.List;
import java.util.UUID;

public record GetUsersByTeamIdsQuery(
        List<UUID> teamIds,
        UserRole   role,
        PageQuery  pageQuery
) {}
