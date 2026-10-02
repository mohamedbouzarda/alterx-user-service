package org.dxc.userservice.user.features.queries.get_user_by_id.application;

import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.in.IGetUserByIdHandler;
import org.dxc.userservice.user.features.queries.get_user_by_id.application.port.out.IGetUserByIdReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

public class GetUserByIdHandler implements IGetUserByIdHandler {

    private final IGetUserByIdReadModel readModel;

    public GetUserByIdHandler(IGetUserByIdReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public UserDetailResponse handle(GetUserByIdQuery query) {
        return readModel.findByExternalAuthId(query.authId())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.authId()));
    }
}
