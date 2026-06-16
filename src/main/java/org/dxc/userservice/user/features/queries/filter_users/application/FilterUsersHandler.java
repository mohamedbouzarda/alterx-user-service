package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the FilterUsers use case.
 *
 * <p>Delegates entirely to the read model — no domain aggregate loaded.
 * Maps JPA projections to DTOs via the injected {@link UserDomainToDto} mapper.
 */
public class FilterUsersHandler implements IFilterUsersHandler {

    private final IFilterUsersReadModel readModel;
    private final UserDomainToDto       mapper;

    public FilterUsersHandler(IFilterUsersReadModel readModel, UserDomainToDto mapper) {
        this.readModel = readModel;
        this.mapper    = mapper;
    }

    @Override
    public PageResult<UserSummaryResponse> handle(FilterUsersQuery query) {
        return PageResult.from(
                readModel.filter(query.filter(), query.pageQuery()),
                mapper::toSummaryResponse
        );
    }
}
