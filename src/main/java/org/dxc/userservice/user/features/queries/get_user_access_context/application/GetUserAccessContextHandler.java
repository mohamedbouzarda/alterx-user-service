package org.dxc.userservice.user.features.queries.get_user_access_context.application;

import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.in.IGetUserAccessContextHandler;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.out.IGetUserAccessContextReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;

import java.util.Optional;

public class GetUserAccessContextHandler implements IGetUserAccessContextHandler {

    private final IGetUserAccessContextReadModel readModel;

    public GetUserAccessContextHandler(IGetUserAccessContextReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public Optional<UserAccessContextResponse> handle(GetUserAccessContextQuery query) {
        return readModel.findById(query.userId());
    }
}
