package org.dxc.userservice.user.features.queries.get_user_by_id.adapter.out;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out.IGetUserByIdReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional(readOnly = true)
public class GetUserByIdJpaAdapter implements IGetUserByIdReadModel {

    private final IUserJpaRepository jpaRepository;

    public GetUserByIdJpaAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<UserDetailResponse> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDetailResponse);
    }

    private UserDetailResponse toDetailResponse(UserJpaEntity e) {
        return new UserDetailResponse(
                e.getId(),
                e.getExternalAuthId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getPhone(),
                e.getBirthday(),
                e.getStatus(),
                e.getRoles(),
                e.getDomainCreatedAt(),
                e.getTeamId(),
                null
        );
    }
}
