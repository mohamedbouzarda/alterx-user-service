package org.dxc.userservice.user.features.queries.shared.dto;

import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;

import java.util.UUID;

public record UserHierarchyResponse(
        UUID                  userId,
        TeamHierarchyResponse hierarchy
) {}
