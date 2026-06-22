package org.dxc.userservice.user.features.queries.get_user_by_email.adapter.out;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.entities.UserJpaEntity;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.out.IGetUserByEmailReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class GetUserByEmailJpaAdapter implements IGetUserByEmailReadModel {

    private final IUserJpaRepository jpaRepository;

    public GetUserByEmailJpaAdapter(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<UserDetailResponse> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(this::toDetailResponse);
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
