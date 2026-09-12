package org.dxc.userservice.user.adapter.out.persistance.jpa.writes;

import org.dxc.userservice.config.AuditorAwareConfig;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.AbstractJpaIntegrationTest;
import org.dxc.userservice.user.adapter.out.persistance.jpa.mapper.UserMapperImpl;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for UserWriteJpaRepositoryAdapter.
 *
 * No @Nested — integration tests use flat @Test methods.
 * @Nested with @DataJpaTest creates one Spring context per inner class,
 * multiplying startup cost and breaking annotation inheritance.
 */
@Import({UserWriteJpaRepositoryAdapter.class, UserMapperImpl.class, AuditorAwareConfig.class})
@DisplayName("UserWriteJpaRepositoryAdapter")
class UserWriteJpaRepositoryAdapterTest extends AbstractJpaIntegrationTest {

    @Autowired
    private UserWriteJpaRepositoryAdapter sut;

    // =========================================================================
    // Fixtures
    // =========================================================================

    private static final Email       EMAIL      = Email.of("fatima@dxc.com");
    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    private User buildActiveUser() {
        return User.reconstitute(
                UUID.randomUUID(), ExternalAuthId.of(UUID.randomUUID().toString()),
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null, null
        );
    }

    // =========================================================================
    // save + findById
    // =========================================================================

    @Test
    @DisplayName("should persist a new User and retrieve it by ID with all fields intact")
    void should_persist_user_and_retrieve_by_id_with_correct_fields() {
        User user = buildActiveUser();

        sut.save(user);
        Optional<User> found = sut.findById(user.getId());

        assertThat(found).isPresent();
        User loaded = found.get();
        assertThat(loaded.getId()).isEqualTo(user.getId());
        assertThat(loaded.getEmail().value()).isEqualTo(EMAIL.value());
        assertThat(loaded.getFirstName().value()).isEqualTo(FIRST_NAME.value());
        assertThat(loaded.getLastName().value()).isEqualTo(LAST_NAME.value());
        assertThat(loaded.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    @DisplayName("should return empty when the ID does not exist")
    void should_return_empty_when_id_does_not_exist() {
        Optional<User> found = sut.findById(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("should update an existing User on the second save")
    void should_update_user_on_second_save() {
        User user = buildActiveUser();
        sut.save(user);

        user.deactivate();
        sut.save(user);

        Optional<User> found = sut.findById(user.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(UserStatus.INACTIVE);
    }

    @Test
    @DisplayName("should persist roles and retrieve them correctly")
    void should_persist_roles_and_retrieve_them() {
        User user = User.reconstitute(
                UUID.randomUUID(), ExternalAuthId.of(UUID.randomUUID().toString()),
                FIRST_NAME, LAST_NAME,
                Email.of("roles@dxc.com"),
                PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(UserRole.ADMIN, UserRole.CHANGE_LEAD),
                Instant.now(), null, null, null
        );

        sut.save(user);
        Optional<User> found = sut.findById(user.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getRoles())
                .containsExactlyInAnyOrder(UserRole.ADMIN, UserRole.CHANGE_LEAD);
    }

    @Test
    @DisplayName("should persist ExternalAuthId and retrieve it correctly")
    void should_persist_external_auth_id_and_retrieve_it() {
        ExternalAuthId externalAuthId = ExternalAuthId.of(UUID.randomUUID().toString());
        User user = User.reconstitute(
                UUID.randomUUID(), externalAuthId,
                FIRST_NAME, LAST_NAME,
                Email.of("extauth@dxc.com"),
                PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null, null
        );

        sut.save(user);
        Optional<User> found = sut.findById(user.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getExternalAuthId().value()).isEqualTo(externalAuthId.value());
    }

    @Test
    @DisplayName("should resolve a user by ExternalAuthId")
    void should_find_by_external_auth_id() {
        ExternalAuthId externalAuthId = ExternalAuthId.of(UUID.randomUUID().toString());
        User user = User.reconstitute(
                UUID.randomUUID(), externalAuthId,
                FIRST_NAME, LAST_NAME,
                Email.of("bysubject@dxc.com"),
                PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null, null
        );
        sut.save(user);

        Optional<User> found = sut.findByExternalAuthId(externalAuthId.value());

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(user.getId());

        assertThat(sut.findByExternalAuthId(UUID.randomUUID().toString())).isEmpty();
    }

    // =========================================================================
    // existsByEmail
    // =========================================================================

    @Test
    @DisplayName("should return true when a user with the given email exists")
    void should_return_true_when_email_exists() {
        sut.save(buildActiveUser());

        assertThat(sut.existsByEmail(EMAIL)).isTrue();
    }

    @Test
    @DisplayName("should return false when no user with the given email exists")
    void should_return_false_when_email_does_not_exist() {
        assertThat(sut.existsByEmail(Email.of("nobody@dxc.com"))).isFalse();
    }
}
