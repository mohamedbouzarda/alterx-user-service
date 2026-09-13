package org.dxc.userservice.user.features.bootstrap;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.commands.assign_role.application.AssignRoleCommand;
import org.dxc.userservice.user.features.commands.assign_role.application.port.in.IAssignRoleHandler;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.dxc.userservice.user.features.queries.filter_users.application.FilterUsersQuery;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.filter_users.application.port.in.IFilterUsersHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * One-time bootstrap of the very first ADMIN user.
 *
 * <p>Solves the cold-start problem: normal user creation requires an
 * authenticated ADMIN caller (enforced at the {@code CreateUserController}
 * level), so the first ADMIN cannot be created through the application
 * itself. This runner is a driving adapter, exactly like a REST controller,
 * except it is triggered by application startup instead of an HTTP request —
 * it composes three already-published use-case ports (FilterUsers,
 * CreateUser, AssignRole) without modifying any of them.
 *
 * <p>Inert unless {@code app.bootstrap.admin.enabled=true}, and a no-op even
 * then if an ADMIN already exists — safe to leave enabled across restarts.
 */
@Component
@ConditionalOnProperty(prefix = "app.bootstrap.admin", name = "enabled", havingValue = "true")
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final IFilterUsersHandler filterUsersHandler;
    private final ICreateUserHandler createUserHandler;
    private final IAssignRoleHandler assignRoleHandler;
    private final AdminBootstrapProperties properties;

    public AdminBootstrapRunner(IFilterUsersHandler filterUsersHandler,
                                 ICreateUserHandler createUserHandler,
                                 IAssignRoleHandler assignRoleHandler,
                                 AdminBootstrapProperties properties) {
        this.filterUsersHandler = filterUsersHandler;
        this.createUserHandler = createUserHandler;
        this.assignRoleHandler = assignRoleHandler;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminAlreadyExists()) {
            log.debug("Bootstrap admin check: an ADMIN already exists — nothing to do.");
            return;
        }

        log.warn("No ADMIN found — bootstrapping the first ADMIN user from app.bootstrap.admin.* config.");

        UUID userId = createUserHandler.handle(new CreateUserCommand(
                FirstName.of(properties.getFirstName()),
                LastName.of(properties.getLastName()),
                Email.of(properties.getEmail()),
                PhoneNumber.of(properties.getPhone()),
                Birthday.of(properties.getBirthday()),
                null
        ));

        assignRoleHandler.handle(new AssignRoleCommand(userId, UserRole.ADMIN));

        log.warn("Bootstrap ADMIN user created [{}] — remember to remove it once a real ADMIN exists.", userId);
    }

    private boolean adminAlreadyExists() {
        UserFilter adminFilter = new UserFilter(null, null, null, null, UserRole.ADMIN, null);
        return filterUsersHandler
                .handle(new FilterUsersQuery(adminFilter, PageQuery.of(0, 1, null)))
                .totalElements() > 0;
    }
}
