package org.dxc.userservice.user.features.queries.get_user_by_id.adapter.out;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out.IGetUserByIdReadModel;
import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class GetUserByIdJpaAdapter implements IGetUserByIdReadModel {

    private final IUserJpaRepository jpaRepository;
    private final ProfilePictureUrlResolver profilePictureUrlResolver;

    public GetUserByIdJpaAdapter(IUserJpaRepository jpaRepository,
                                 ProfilePictureUrlResolver profilePictureUrlResolver) {
        this.jpaRepository = jpaRepository;
        this.profilePictureUrlResolver = profilePictureUrlResolver;
    }

    @Override
    public Optional<UserDetailResponse> findByExternalAuthId(String authId) {
        return jpaRepository.findByExternalAuthId(authId).map(this::toDetailResponse);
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
                profilePictureUrlResolver.toUrl(e.getProfilePicturePath())
        );
    }
}
