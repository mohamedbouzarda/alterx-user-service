package org.dxc.userservice.user.features.queries.get_users_by_team_ids.adapter.out;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.out.IGetUsersByTeamIdsReadModel;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class GetUsersByTeamIdsJpaAdapter implements IGetUsersByTeamIdsReadModel {

    private final IUserJpaRepository jpaRepository;

    public GetUsersByTeamIdsJpaAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Page<IUserSummaryProjection> findByTeamIds(List<UUID> teamIds, UserRole role, PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);
        return role != null
                ? jpaRepository.findSummariesByTeamIdsAndRole(teamIds, role, pageable)
                : jpaRepository.findSummariesByTeamIds(teamIds, pageable);
    }

    private Pageable toPageable(PageQuery pageQuery) {
        return PageRequest.of(pageQuery.page(), pageQuery.size(),
                Sort.by("domainCreatedAt").descending());
    }
}
