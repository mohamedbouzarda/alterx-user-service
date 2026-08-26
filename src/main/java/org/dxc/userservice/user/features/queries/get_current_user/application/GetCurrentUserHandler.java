package org.dxc.userservice.user.features.queries.get_current_user.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.in.IGetCurrentUserHandler;
import org.dxc.userservice.user.features.queries.get_current_user.application.port.out.IGetCurrentUserReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;

/**
 * Returns the safe profile summary for the authenticated caller.
 */
public class GetCurrentUserHandler implements IGetCurrentUserHandler {

    private final IGetCurrentUserReadModel readModel;

    public GetCurrentUserHandler(IGetCurrentUserReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public UserSummaryResponse handle(GetCurrentUserQuery query) {
        return readModel.findByExternalAuthId(query.externalAuthId())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.externalAuthId()));
    }
}
