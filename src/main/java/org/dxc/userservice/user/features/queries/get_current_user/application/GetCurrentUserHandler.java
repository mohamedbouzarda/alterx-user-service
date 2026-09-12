package org.dxc.userservice.user.features.queries.get_current_user.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.queries.get_current_user.application.dto.CurrentUserResponse;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.in.IGetCurrentUserHandler;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.out.IGetCurrentUserReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

import java.util.Comparator;

/**
 * Returns the safe profile summary for the authenticated caller.
 */
public class GetCurrentUserHandler implements IGetCurrentUserHandler {

    private final IGetCurrentUserReadModel readModel;

    public GetCurrentUserHandler(IGetCurrentUserReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public CurrentUserResponse handle(GetCurrentUserQuery query) {
        UserSummaryResponse profile = readModel.findByExternalAuthId(query.externalAuthId())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.externalAuthId()));

        return new CurrentUserResponse(
                profile.id(),
                profile.firstName(),
                profile.lastName(),
                profile.email(),
                profile.phone(),
                profile.status(),
                profile.createdAt(),
                profile.teamId(),
                query.roles().stream().sorted(Comparator.comparing(Enum::name)).toList(),
                profile.imageUrl()
        );
    }
}
