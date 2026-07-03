package org.dxc.userservice.user.features.queries.get_deleted_users.application;

import org.dxc.userservice.shared.adapter.out.persistence.jpa.repositories.IUserJpaRepository;
import org.dxc.userservice.user.features.queries.get_deleted_users.application.port.in.IGetDeletedUsersHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GetDeletedUsersHandler implements IGetDeletedUsersHandler {

    private final IUserJpaRepository jpaRepository;

    public GetDeletedUsersHandler(IUserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<DeletedUserResponse> handle() {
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
                        u.getDeletedAt()))
                .toList();
    }
}
