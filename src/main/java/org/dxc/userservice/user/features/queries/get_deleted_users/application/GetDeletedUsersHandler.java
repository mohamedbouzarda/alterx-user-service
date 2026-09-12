package org.dxc.userservice.user.features.queries.get_deleted_users.application;

import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in.IGetDeletedUsersHandler;
import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;

import java.util.List;

public class GetDeletedUsersHandler implements IGetDeletedUsersHandler {

    private final IUserJpaRepository jpaRepository;
    private final ProfilePictureUrlResolver profilePictureUrlResolver;

    public GetDeletedUsersHandler(IUserJpaRepository jpaRepository,
                                  ProfilePictureUrlResolver profilePictureUrlResolver) {
        this.jpaRepository = jpaRepository;
        this.profilePictureUrlResolver = profilePictureUrlResolver;
    }

    @Override
    public List<DeletedUserResponse> handle(GetDeletedUsersQuery query) {
        return jpaRepository.findAllDeleted().stream()
                .map(u -> new DeletedUserResponse(
                        u.getId(),
                        u.getFirstName(),
                        u.getLastName(),
                        u.getEmail(),
                        u.getPhone(),
                        u.getStatus(),
                        u.getDomainCreatedAt(),
                        u.getTeamId(),
                        u.getDeletedAt(),
                        profilePictureUrlResolver.toUrl(u.getProfilePicturePath())))
                .toList();
    }
}
