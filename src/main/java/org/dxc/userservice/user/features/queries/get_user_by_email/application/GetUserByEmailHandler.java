package org.dxc.userservice.user.features.queries.get_user_by_email.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.in.IGetUserByEmailHandler;
import org.dxc.userservice.user.features.queries.get_user_by_email.application.port.out.IGetUserByEmailReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserDetailResponse;

public class GetUserByEmailHandler implements IGetUserByEmailHandler {

    private final IGetUserByEmailReadModel readModel;

    public GetUserByEmailHandler(IGetUserByEmailReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public UserDetailResponse handle(GetUserByEmailQuery query) {
        Email email = Email.of(query.email());

        return readModel.findByEmail(email.value())
                .orElseThrow(() -> new ResourceNotFoundException("User", query.email()));
    }
}
