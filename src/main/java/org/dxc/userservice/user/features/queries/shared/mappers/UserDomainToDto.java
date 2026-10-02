package org.dxc.userservice.user.features.queries.shared.mappers;

import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.springframework.stereotype.Component;

/**
 * Converts JPA projections to query DTOs.
 *
 * <p>Spring-managed so it can be injected (and mocked) in handlers and tests.
 * No MapStruct — plain Java, trivially testable.
 */
@Component
public class UserDomainToDto {

    private final ProfilePictureUrlResolver profilePictureUrlResolver;

    public UserDomainToDto(ProfilePictureUrlResolver profilePictureUrlResolver) {
        this.profilePictureUrlResolver = profilePictureUrlResolver;
    }

    public UserSummaryResponse toSummaryResponse(IUserSummaryProjection projection) {
        return new UserSummaryResponse(
                projection.getId(),
                projection.getExternalAuthId(),
                projection.getFirstName(),
                projection.getLastName(),
                projection.getEmail(),
                projection.getPhone(),
                projection.getStatus(),
                projection.getCreatedAt(),
                projection.getTeamId(),
                profilePictureUrlResolver.toUrl(projection.getProfilePicturePath()),
                projection.getRoles()
        );
    }
}
