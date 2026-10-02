package org.dxc.userservice.user.features.queries.filter_users.adapter.out;

import com.querydsl.core.types.Predicate;
import org.dxc.userservice.user.adapter.out.persistance.jpa.predicates.UserPredicateBuilder;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.UserRolesAttacher;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@Transactional(readOnly = true)
public class FilterUsersJpaAdapter implements IFilterUsersReadModel {

    private final IUserJpaRepository jpaRepository;
    private final UserRolesAttacher  rolesAttacher;

    public FilterUsersJpaAdapter(IUserJpaRepository jpaRepository, UserRolesAttacher rolesAttacher) {
        this.jpaRepository = jpaRepository;
        this.rolesAttacher = rolesAttacher;
    }

    @Override
    public Page<IUserSummaryProjection> filter(UserFilter filter, PageQuery pageQuery) {
        Pageable pageable = toPageable(pageQuery);

        Predicate predicate = UserPredicateBuilder.builder()
                .firstName(filter.firstName())
                .lastName(filter.lastName())
                .email(filter.email())
                .status(filter.status())
                .roles(filter.roles())
                .teamId(filter.teamId())
                .excludeId(filter.excludeUserId())
                .teamIdIn(filter.teamIds())
                .build();

        if (predicate == null)
            return withRoles(jpaRepository.findAllSummaries(pageable));

        var entityPage = jpaRepository.findAll(predicate, pageable);

        List<UUID> ids = entityPage.getContent().stream()
                .map(e -> e.getId())
                .toList();

        if (ids.isEmpty())
            return Page.empty(pageable);

        Map<UUID, IUserSummaryProjection> byId = jpaRepository.findSummariesByIds(ids)
                .stream()
                .collect(Collectors.toMap(IUserSummaryProjection::getId, p -> p));
        List<IUserSummaryProjection> ordered = ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .toList();
        return withRoles(new PageImpl<>(ordered, pageable, entityPage.getTotalElements()));
    }

    @Override
    public List<UUID> findDistinctTeamIdsByRole(UserRole role) {
        return jpaRepository.findDistinctTeamIdsByRole(role);
    }

    private Pageable toPageable(PageQuery pageQuery) {
        if (pageQuery.sort() == null)
            return PageRequest.of(pageQuery.page(), pageQuery.size());

        Sort sort = pageQuery.sort().isAscending()
                ? Sort.by(pageQuery.sort().field()).ascending()
                : Sort.by(pageQuery.sort().field()).descending();

        return PageRequest.of(pageQuery.page(), pageQuery.size(), sort);
    }

    private Page<IUserSummaryProjection> withRoles(Page<IUserSummaryProjection> page) {
        if (page.isEmpty())
            return page;

        List<IUserSummaryProjection> withRoles = rolesAttacher.attach(page.getContent());
        return new PageImpl<>(withRoles, page.getPageable(), page.getTotalElements());
    }
}
