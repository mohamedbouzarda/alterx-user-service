package org.dxc.userservice.user.features.queries.get_users_by_role.application;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.in.IGetUsersByRoleHandler;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the GetUsersByRole use case.
 *
 * <p>Delegates to a read model — no domain aggregate loaded.
 * Maps projections to DTOs via the injected {@link UserDomainToDto} mapper.
 */
public class GetUsersByRoleHandler implements IGetUsersByRoleHandler {

    private final IGetUsersByRoleReadModel readModel;
    private final UserDomainToDto          mapper;

    public GetUsersByRoleHandler(IGetUsersByRoleReadModel readModel, UserDomainToDto mapper) {
        this.readModel = readModel;
        this.mapper    = mapper;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(GetUsersByRoleQuery query) {
        return PageResult.from(
                readModel.findByRole(query.role(), query.status(), query.pageQuery()),
                mapper::toSummaryResponse
        );
    }
}
