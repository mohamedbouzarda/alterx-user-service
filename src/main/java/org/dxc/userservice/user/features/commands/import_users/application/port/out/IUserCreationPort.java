package org.dxc.userservice.user.features.commands.import_users.application.port.out;

import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;

import java.util.UUID;

public interface IUserCreationPort {
    UUID createUser(FirstName firstName, LastName lastName, Email email,
                    PhoneNumber phone, Birthday birthday);
}
