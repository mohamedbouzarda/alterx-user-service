package org.dxc.userservice.user.features.queries.get_current_user.adapter.out;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.out.IGetCurrentUserReadModel;
import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * JPA read adapter for the authenticated caller profile query.
 */
@Repository
@Transactional(readOnly = true)
public class GetCurrentUserJpaAdapter implements IGetCurrentUserReadModel {

    private final IUserJpaRepository jpaRepository;
    private final ProfilePictureUrlResolver profilePictureUrlResolver;

    public GetCurrentUserJpaAdapter(IUserJpaRepository jpaRepository,
                                    ProfilePictureUrlResolver profilePictureUrlResolver) {
        this.jpaRepository = jpaRepository;
        this.profilePictureUrlResolver = profilePictureUrlResolver;
    }

    @Override
    public Optional<UserSummaryResponse> findByExternalAuthId(String externalAuthId) {
        return jpaRepository.findByExternalAuthId(externalAuthId).map(this::toSummaryResponse);
    }

    private UserSummaryResponse toSummaryResponse(UserJpaEntity user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getExternalAuthId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getStatus(),
                user.getDomainCreatedAt(),
                user.getTeamId(),
                profilePictureUrlResolver.toUrl(user.getProfilePicturePath()),
                user.getRoles()
        );
    }
}
