package org.dxc.userservice.user.features.queries.get_deleted_users.application;

import org.dxc.userservice.user.adapter.out.persistance.jpa.entities.UserJpaEntity;
import org.dxc.userservice.user.adapter.out.persistance.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in.IGetDeletedUsersHandler;
import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
        List<UserJpaEntity> deletedUsers = jpaRepository.findAllDeleted();

        List<UUID> ids = deletedUsers.stream().map(UserJpaEntity::getId).toList();

        Map<UUID, Set<UserRole>> rolesByUserId = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : jpaRepository.findRoleAssignmentsByUserIdsIncludingDeleted(ids)) {
                UUID userId = (UUID) row[0];
                UserRole role = UserRole.valueOf((String) row[1]);
                rolesByUserId.computeIfAbsent(userId, id -> new HashSet<>()).add(role);
            }
        }

        return deletedUsers.stream()
                .map(u -> new DeletedUserResponse(
                        u.getId(),
                        u.getExternalAuthId(),
                        u.getFirstName(),
                        u.getLastName(),
                        u.getEmail(),
                        u.getPhone(),
                        u.getStatus(),
                        u.getDomainCreatedAt(),
                        u.getTeamId(),
                        u.getDeletedAt(),
                        profilePictureUrlResolver.toUrl(u.getProfilePicturePath()),
                        rolesByUserId.getOrDefault(u.getId(), Set.of())))
                .toList();
    }
}
