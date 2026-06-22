package org.dxc.userservice.user.features.queries.get_user_hierarchy.adapter.out;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.out.IGetUserHierarchyReadModel;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class GetUserHierarchyJpaAdapter implements IGetUserHierarchyReadModel {

    private final IUserJpaRepository jpaRepository;

    public GetUserHierarchyJpaAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<UUID> findTeamIdByUserId(UUID userId) {
        if (!jpaRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", userId);
        }
        return jpaRepository.findTeamIdByUserId(userId);
    }
}
