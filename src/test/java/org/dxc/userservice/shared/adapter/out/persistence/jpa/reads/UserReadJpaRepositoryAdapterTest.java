package org.dxc.userservice.shared.adapter.out.persistence.jpa.reads;

import org.dxc.userservice.shared.adapter.out.config.AuditorAwareConfig;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.AbstractJpaIntegrationTest;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.mapper.UserMapperImpl;
import org.dxc.userservice.shared.adapter.out.persistence.jpa.writes.UserWriteJpaRepositoryAdapter;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.dxc.userservice.user.features.queries.filter_users.application.UserFilter;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import({
        UserWriteJpaRepositoryAdapter.class,
        UserReadJpaRepositoryAdapter.class,
        UserMapperImpl.class,
        AuditorAwareConfig.class
})
@DisplayName("UserReadJpaRepositoryAdapter")
class UserReadJpaRepositoryAdapterTest extends AbstractJpaIntegrationTest {

    @Autowired
    private UserWriteJpaRepositoryAdapter writeAdapter;

    @Autowired
    private UserReadJpaRepositoryAdapter sut;

    private static final PhoneNumber PHONE   = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY = Birthday.of(LocalDate.of(1995, 6, 15));

    private User buildUser(String email, String firstName, UserStatus status, Set<UserRole> roles) {
        return User.reconstitute(
                UUID.randomUUID(), null,
                FirstName.of(firstName), LastName.of("Zahrae"),
                Email.of(email), PHONE, BIRTHDAY,
                status, roles, Instant.now()
        );
    }

    @BeforeEach
    void seedData() {
        writeAdapter.save(buildUser("fatima@dxc.com", "Fatima",
                UserStatus.ACTIVE,   Set.of(UserRole.CHANGE_LEAD)));
        writeAdapter.save(buildUser("nadia@dxc.com",  "Nadia",
                UserStatus.ACTIVE,   Set.of(UserRole.TEAM_LEAD)));
        writeAdapter.save(buildUser("sara@dxc.com",   "Sara",
                UserStatus.INACTIVE, Set.of(UserRole.CHANGE_LEAD)));
    }

    // =========================================================================
    // findByRole
    // =========================================================================

    @Test
    @DisplayName("should return all users holding the role when status is null")
    void should_return_all_users_holding_role_when_status_is_null() {
        Page<IUserSummaryProjection> result =
                sut.findByRole(UserRole.CHANGE_LEAD, null, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("should filter by status when status is provided")
    void should_filter_by_status_when_status_is_provided() {
        Page<IUserSummaryProjection> result =
                sut.findByRole(UserRole.CHANGE_LEAD, UserStatus.ACTIVE, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("fatima@dxc.com");
    }

    @Test
    @DisplayName("should return empty when no users hold the role")
    void should_return_empty_when_no_users_hold_the_role() {
        Page<IUserSummaryProjection> result =
                sut.findByRole(UserRole.ADMIN, null, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("should return projections with correctly mapped fields")
    void should_return_projections_with_correctly_mapped_fields() {
        Page<IUserSummaryProjection> result =
                sut.findByRole(UserRole.TEAM_LEAD, UserStatus.ACTIVE, PageQuery.defaultPage());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("nadia@dxc.com");
        assertThat(result.getContent().get(0).getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    // =========================================================================
    // filter
    // =========================================================================

    @Test
    @DisplayName("should return all users when filter is empty")
    void should_return_all_users_when_filter_is_empty() {
        Page<IUserSummaryProjection> result =
                sut.filter(UserFilter.empty(), PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isEqualTo(3);
    }

    @Test
    @DisplayName("should filter by status")
    void should_filter_by_status() {
        UserFilter filter = new UserFilter(null, null, null, UserStatus.ACTIVE, null);

        Page<IUserSummaryProjection> result = sut.filter(filter, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent())
                .extracting(IUserSummaryProjection::getStatus)
                .containsOnly(UserStatus.ACTIVE);
    }

    @Test
    @DisplayName("should filter by role")
    void should_filter_by_role() {
        UserFilter filter = new UserFilter(null, null, null, null, UserRole.CHANGE_LEAD);

        Page<IUserSummaryProjection> result = sut.filter(filter, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    @Test
    @DisplayName("should combine status and role filters")
    void should_combine_status_and_role_filters() {
        UserFilter filter = new UserFilter(
                null, null, null, UserStatus.INACTIVE, UserRole.CHANGE_LEAD);

        Page<IUserSummaryProjection> result = sut.filter(filter, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("sara@dxc.com");
    }

    @Test
    @DisplayName("should return empty page when no users match the filter")
    void should_return_empty_page_when_no_users_match_the_filter() {
        UserFilter filter = new UserFilter(null, null, null, null, UserRole.ADMIN);

        Page<IUserSummaryProjection> result = sut.filter(filter, PageQuery.defaultPage());

        assertThat(result.getTotalElements()).isZero();
    }
}