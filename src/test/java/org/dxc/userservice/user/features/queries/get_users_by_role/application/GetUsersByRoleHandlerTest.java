package org.dxc.userservice.user.features.queries.get_users_by_role.application;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_users_by_role.application.port.out.IGetUsersByRoleReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.mappers.UserDomainToDto;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GetUsersByRoleHandler")
class GetUsersByRoleHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IGetUsersByRoleReadModel readModel;
    private GetUsersByRoleHandler    sut;

    @BeforeEach
    void setUp() {
        readModel = mock(IGetUsersByRoleReadModel.class);
        sut = new GetUsersByRoleHandler(readModel, new UserDomainToDto());
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static final UserRole  ROLE     = UserRole.CHANGE_LEAD;
    private static final PageQuery PAGE     = PageQuery.defaultPage();

    /**
     * Builds a mock IUserSummaryProjection with all required getters stubbed.
     * toSummaryResponse() calls every getter — they must be non-null.
     */
    private IUserSummaryProjection mockProjection() {
        IUserSummaryProjection projection = mock(IUserSummaryProjection.class);
        when(projection.getId()).thenReturn(UUID.randomUUID());
        when(projection.getFirstName()).thenReturn("Fatima");
        when(projection.getLastName()).thenReturn("Zahrae");
        when(projection.getEmail()).thenReturn("fatima@dxc.com");
        when(projection.getPhone()).thenReturn("+212600000000");
        when(projection.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(projection.getCreatedAt()).thenReturn(Instant.now());
        return projection;
    }

    private GetUsersByRoleQuery queryWithStatus(UserStatus status) {
        return new GetUsersByRoleQuery(ROLE, status, PAGE);
    }

    // =========================================================================
    // With results
    // =========================================================================

    @Nested
    @DisplayName("When the read model returns matching users")
    class WhenUsersExistForRole {

        @BeforeEach
        void stubReadModel() {
            IUserSummaryProjection projection = mockProjection();
            when(readModel.findByRole(eq(ROLE), any(), any()))
                    .thenReturn(new PageImpl<>(List.of(projection),
                            PageRequest.of(0, 20), 1));
        }

        @Test
        @DisplayName("should return a non-empty PageResult when users exist for the role")
        void should_return_non_empty_page_result_when_users_exist_for_role() {
            PageResult<UserSummaryResponse> result = sut.handle(queryWithStatus(null));

            assertThat(result.content()).hasSize(1);
        }

        @Test
        @DisplayName("should return correct pagination metadata when users exist for the role")
        void should_return_correct_pagination_metadata_when_users_exist_for_role() {
            PageResult<UserSummaryResponse> result = sut.handle(queryWithStatus(null));

            assertThat(result.totalElements()).isEqualTo(1);
            assertThat(result.page()).isEqualTo(0);
        }

        @Test
        @DisplayName("should map projections to UserSummaryResponse correctly")
        void should_map_projections_to_summary_response_correctly() {
            PageResult<UserSummaryResponse> result = sut.handle(queryWithStatus(null));

            UserSummaryResponse dto = result.content().get(0);
            assertThat(dto.firstName()).isEqualTo("Fatima");
            assertThat(dto.email()).isEqualTo("fatima@dxc.com");
            assertThat(dto.status()).isEqualTo(UserStatus.ACTIVE);
        }

        @Test
        @DisplayName("should pass the status filter through to the read model when status is provided")
        void should_pass_status_filter_to_read_model_when_status_is_provided() {
            // status=ACTIVE is passed through — verified by read model receiving it
            sut.handle(queryWithStatus(UserStatus.ACTIVE));

            org.mockito.Mockito.verify(readModel)
                    .findByRole(ROLE, UserStatus.ACTIVE, PAGE);
        }
    }

    // =========================================================================
    // Empty results
    // =========================================================================

    @Nested
    @DisplayName("When no users match the role")
    class WhenNoUsersExistForRole {

        @BeforeEach
        void stubReadModelEmpty() {
            when(readModel.findByRole(any(), any(), any()))
                    .thenReturn(new PageImpl<>(List.of(),
                            PageRequest.of(0, 20), 0));
        }

        @Test
        @DisplayName("should return an empty PageResult when no users match the role")
        void should_return_empty_page_result_when_no_users_match_role() {
            PageResult<UserSummaryResponse> result = sut.handle(queryWithStatus(null));

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
        }
    }
}