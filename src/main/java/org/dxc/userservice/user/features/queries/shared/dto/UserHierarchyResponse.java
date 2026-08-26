package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;

import java.util.UUID;

public record UserHierarchyResponse(
        UUID                  userId,
        TeamHierarchyResponse hierarchy
) {}
