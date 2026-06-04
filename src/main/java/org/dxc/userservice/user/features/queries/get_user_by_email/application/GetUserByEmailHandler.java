package org.dxc.userservice.user.features.queries.get_user_by_email.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in.IGetUserByEmailHandler;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;

/**
 * Handler for the GetUserByEmail use case.
 *
 * <p>Constructs an {@link Email} Value Object from the raw query string —
 * this validates and normalizes the email before hitting the DB.
 * If the email format is invalid, {@code Email.of()} throws
 * {@code InvalidValueObjectException} which maps to 422.
 */
public class GetUserByEmailHandler implements IGetUserByEmailHandler {

    private final IUserRepository userRepository;

    public GetUserByEmailHandler(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetailResponse handle(GetUserByEmailQuery query) {
        Email email = Email.of(query.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", query.email()));

        return UserDomainToDto.toDetailResponse(user);
    }
}