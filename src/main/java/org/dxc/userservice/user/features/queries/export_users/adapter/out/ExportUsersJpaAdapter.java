package org.dxc.userservice.user.features.queries.export_users.adapter.out;

import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.export_users.application.port.out.IExportUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.UserRolesAttacher;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class ExportUsersJpaAdapter implements IExportUsersReadModel {

    private final IUserJpaRepository jpaRepository;
    private final UserRolesAttacher  rolesAttacher;

    public ExportUsersJpaAdapter(IUserJpaRepository jpaRepository, UserRolesAttacher rolesAttacher) {
        this.jpaRepository = jpaRepository;
        this.rolesAttacher = rolesAttacher;
    }

    @Override
    public List<IUserSummaryProjection> findByIds(List<UUID> ids) {
        if (ids.isEmpty())
            return List.of();

        return rolesAttacher.attach(jpaRepository.findSummariesByIds(ids));
    }
}
