package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("FilterUsersHandler")
class FilterUsersHandlerTest {

    // =========================================================================
    // Collaborateurs & SUT
    // =========================================================================

    private IFilterUsersReadModel readModel;
    private FilterUsersHandler    sut;

    @BeforeEach
    void setUp() {
        readModel = mock(IFilterUsersReadModel.class);
        sut = new FilterUsersHandler(readModel, new UserDomainToDto());
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static final PageQuery PAGE = PageQuery.defaultPage();

    /**
     * Builds a mock IUserSummaryProjection with all required getters stubbed.
     */
    private IUserSummaryProjection mockProjection(String firstName, String email) {
        IUserSummaryProjection projection = mock(IUserSummaryProjection.class);
        when(projection.getId()).thenReturn(UUID.randomUUID());
        when(projection.getFirstName()).thenReturn(firstName);
        when(projection.getLastName()).thenReturn("Zahrae");
        when(projection.getEmail()).thenReturn(email);
        when(projection.getPhone()).thenReturn("+212600000000");
        when(projection.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(projection.getCreatedAt()).thenReturn(Instant.now());
        return projection;
    }

    private FilterUsersQuery queryWith(UserFilter filter) {
        return new FilterUsersQuery(filter, PAGE);
    }

    // =========================================================================
    // With results — filters applied
    // =========================================================================

    @Nested
    @DisplayName("When the read model returns matching users")
    class WhenUsersMatchTheFilter {

        @BeforeEach
        void stubReadModel() {
            // Pre-create projections BEFORE opening the when() context.
            // Calling mockProjection() inside List.of() inside .thenReturn()
            // would nest a when() inside another open when() — Mockito rejects that.
            IUserSummaryProjection p1 = mockProjection("Fatima", "fatima@dxc.com");
            IUserSummaryProjection p2 = mockProjection("Nadia",  "nadia@dxc.com");

            when(readModel.filter(any(), any()))
                    .thenReturn(new PageImpl<>(
                            List.of(p1, p2),
                            PageRequest.of(0, 20), 2));
        }

        @Test
        @DisplayName("should return a PageResult with the correct number of items when users match")
        void should_return_page_result_with_correct_item_count_when_users_match() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(queryWith(UserFilter.empty()));

            assertThat(result.content()).hasSize(2);
        }

        @Test
        @DisplayName("should return correct total elements in pagination metadata")
        void should_return_correct_total_elements_in_pagination_metadata() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(queryWith(UserFilter.empty()));

            assertThat(result.totalElements()).isEqualTo(2);
        }

        @Test
        @DisplayName("should map projections to UserSummaryResponse with correct field values")
        void should_map_projections_to_summary_response_with_correct_field_values() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(queryWith(UserFilter.empty()));

            assertThat(result.content())
                    .extracting(UserSummaryResponse::email)
                    .containsExactlyInAnyOrder("fatima@dxc.com", "nadia@dxc.com");
        }

        @Test
        @DisplayName("should pass the filter and pageQuery through to the read model")
        void should_delegate_filter_and_page_query_to_read_model() {
            UserFilter filter = new UserFilter("Fatima", null, null, UserStatus.ACTIVE, null);
            FilterUsersQuery query = queryWith(filter);

            sut.handle(query);

            verify(readModel).filter(filter, PAGE);
        }
    }

    // =========================================================================
    // Empty results
    // =========================================================================

    @Nested
    @DisplayName("When no users match the filter")
    class WhenNoUsersMatchTheFilter {

        @BeforeEach
        void stubReadModelEmpty() {
            when(readModel.filter(any(), any()))
                    .thenReturn(new PageImpl<>(List.of(),
                            PageRequest.of(0, 20), 0));
        }

        @Test
        @DisplayName("should return an empty PageResult when no users match the filter")
        void should_return_empty_page_result_when_no_users_match_filter() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(queryWith(UserFilter.empty()));

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
        }
    }
}