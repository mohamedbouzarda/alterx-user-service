package org.dxc.userservice.user.features.queries.get_user_access_context.adapter.out;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.out.IGetUserAccessContextReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
@Transactional(readOnly = true)
public class GetUserAccessContextJpaAdapter implements IGetUserAccessContextReadModel {

    private final IUserJpaRepository jpaRepository;

    public GetUserAccessContextJpaAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<UserAccessContextResponse> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toAccessContext);
    }

    @Override
    public Optional<UUID> findTeamIdById(UUID id) {
        return jpaRepository.findById(id).map(UserJpaEntity::getTeamId);
    }

    private UserAccessContextResponse toAccessContext(UserJpaEntity e) {
        return new UserAccessContextResponse(
                e.getId(),
                e.getStatus() == UserStatus.ACTIVE,
                e.getRoles().stream().map(Enum::name).collect(Collectors.toUnmodifiableSet()),
                null,
                e.getExternalAuthId()
        );
    }
}
