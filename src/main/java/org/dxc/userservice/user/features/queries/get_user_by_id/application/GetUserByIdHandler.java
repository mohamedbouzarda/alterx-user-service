package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the GetUserById use case.
 *
 * <p>Loads the full User aggregate via {@link IUserRepository} — same repository
 * used by command handlers. No separate read model needed for a single-entity
 * detail query.
 *
 * <p>Maps the domain aggregate to {@link UserDetailResponse} via the
 * static mapper {@link UserDomainToDto} — no MapStruct, no Spring bean.
 */
public class GetUserByIdHandler implements IGetUserByIdHandler {

    private final IUserRepository userRepository;

    public GetUserByIdHandler(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetailResponse handle(GetUserByIdQuery query) {
        User user = userRepository.findById(query.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.userId()));

        return UserDomainToDto.toDetailResponse(user);
    }
}