package org.dxc.userservice.user.features.commands.import_users.adapter.out;

import org.dxc.userservice.user.application.UserCreationService;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.import_users.application.port.out.IUserCreationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Adapter implementing {@link IUserCreationPort} for the import_users slice.
 *
 * <p>Provides per-row transaction isolation: each call to {@link #createUser} runs
 * in its own {@code @Transactional} boundary so a failure on row N rolls back only
 * that row without affecting already-committed rows.
 *
 * <p>Business orchestration lives in {@link UserCreationService} — this adapter
 * is responsible only for the transaction boundary.
 */
@Service
public class UserCreationAdapter implements IUserCreationPort {

    private final UserCreationService creationService;

    public UserCreationAdapter(UserCreationService creationService) {
        this.creationService = creationService;
    }

    @Override
    @Transactional
    public UUID createUser(FirstName firstName, LastName lastName, Email email,
                           PhoneNumber phone, Birthday birthday) {
        return creationService.createUser(firstName, lastName, email, phone, birthday);
    }
}
