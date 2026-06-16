package org.dxc.userservice.user.features.commands.import_users.adapter.out;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.import_users.application.port.out.IUserCreationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserCreationAdapter implements IUserCreationPort {

    private final IUserRepository userRepository;
    private final IIdentityProviderPort identityProviderPort;
    private final IEventPublisher eventPublisher;

    public UserCreationAdapter(IUserRepository userRepository,
                               IIdentityProviderPort identityProviderPort,
                               IEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.identityProviderPort = identityProviderPort;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public UUID createUser(FirstName firstName, LastName lastName, Email email,
                           PhoneNumber phone, Birthday birthday) {
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("User", email.value());
        }

        ExternalAuthId externalAuthId = identityProviderPort.createUser(firstName, lastName, email);

        User user = User.createUserBuilder()
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .phone(phone)
                .birthday(birthday)
                .externalAuthId(externalAuthId)
                .build();

        userRepository.save(user);
        eventPublisher.publishAll(user.pullDomainEvents());
        return user.getId();
    }
}
