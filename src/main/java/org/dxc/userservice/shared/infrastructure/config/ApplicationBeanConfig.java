package org.dxc.userservice.shared.infrastructure.config;

import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.UserCreationService;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Explicit Spring bean registrations for application-layer services.
 *
 * <p>Application services carry no Spring annotations by design — the domain and
 * application layers must remain framework-free. This configuration class is the
 * single place where Spring wires those plain-Java objects into the container.
 */
@Configuration
public class ApplicationBeanConfig {

    @Bean
    public UserCreationService userCreationService(IUserRepository userRepository,
                                                   IIdentityProviderPort identityProviderPort,
                                                   IEventPublisher eventPublisher) {
        return new UserCreationService(userRepository, identityProviderPort, eventPublisher);
    }
}
