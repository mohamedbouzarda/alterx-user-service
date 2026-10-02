package org.dxc.userservice.user.features.queries.filter_users.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.filter_users.application.port.out.IFilterUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserSummaryResponse;
import org.dxc.userservice.user.features.queries.shared.ProfilePictureUrlResolver;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("FilterUsersHandler")
class FilterUsersHandlerTest {

    private IFilterUsersReadModel readModel;
    private ITeamService          teamService;
    private FilterUsersHandler    sut;

    @BeforeEach
    void setUp() {
        readModel = mock(IFilterUsersReadModel.class);
        teamService = mock(ITeamService.class);
        sut = new FilterUsersHandler(readModel, new UserDomainToDto(mock(ProfilePictureUrlResolver.class)), teamService);
    }

    private static final PageQuery PAGE = PageQuery.defaultPage();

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
        return new FilterUsersQuery(filter, PAGE, false, null);
    }

    private TeamHierarchyResponse hierarchyInCampus(UUID teamId, UUID campusId) {
        return new TeamHierarchyResponse(
                teamId, "Engineering",
                UUID.randomUUID(), "IT Dept",
                campusId, "HQ Campus",
                UUID.randomUUID(), "AlterX Group",
                UUID.randomUUID(), "Casablanca",
                UUID.randomUUID(), "Morocco"
        );
    }

    // =========================================================================
    // With results
    // =========================================================================

    @Nested
    @DisplayName("When the read model returns matching users")
    class WhenUsersMatchTheFilter {

        @BeforeEach
        void stubReadModel() {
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
            UserFilter filter = new UserFilter("Fatima", null, null, UserStatus.ACTIVE, null, null, null, null);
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

    // =========================================================================
    // CHANGE_LEAD campus-scoping — server-side, cannot be bypassed via params
    // =========================================================================

    @Nested
    @DisplayName("When the caller is a CHANGE_LEAD")
    class WhenCallerIsChangeLead {

        private static final UUID CALLER_TEAM_ID = UUID.randomUUID();
        private static final UUID CAMPUS_ID      = UUID.randomUUID();
        private static final UUID OTHER_CAMPUS_ID = UUID.randomUUID();
        private static final UUID TEAM_LEAD_TEAM_SAME_CAMPUS  = UUID.randomUUID();
        private static final UUID TEAM_LEAD_TEAM_OTHER_CAMPUS = UUID.randomUUID();

        private FilterUsersQuery changeLeadQueryWith(UserFilter filter) {
            return new FilterUsersQuery(filter, PAGE, true, CALLER_TEAM_ID);
        }

        @BeforeEach
        void stubReadModel() {
            when(readModel.filter(any(), any()))
                    .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        }

        @Test
        @DisplayName("should force roles to TEAM_LEAD and restrict teamIds to the caller's own campus")
        void should_restrict_to_team_leads_in_callers_campus() {
            when(teamService.getTeamHierarchy(CALLER_TEAM_ID.toString()))
                    .thenReturn(Optional.of(hierarchyInCampus(CALLER_TEAM_ID, CAMPUS_ID)));
            when(readModel.findDistinctTeamIdsByRole(UserRole.TEAM_LEAD))
                    .thenReturn(List.of(TEAM_LEAD_TEAM_SAME_CAMPUS, TEAM_LEAD_TEAM_OTHER_CAMPUS));
            when(teamService.getTeamHierarchy(TEAM_LEAD_TEAM_SAME_CAMPUS.toString()))
                    .thenReturn(Optional.of(hierarchyInCampus(TEAM_LEAD_TEAM_SAME_CAMPUS, CAMPUS_ID)));
            when(teamService.getTeamHierarchy(TEAM_LEAD_TEAM_OTHER_CAMPUS.toString()))
                    .thenReturn(Optional.of(hierarchyInCampus(TEAM_LEAD_TEAM_OTHER_CAMPUS, OTHER_CAMPUS_ID)));

            // Client tries to request a different role/team — must be ignored.
            UserFilter requested = new UserFilter(null, null, null, null, Set.of(UserRole.ADMIN), UUID.randomUUID(), null, null);
            sut.handle(changeLeadQueryWith(requested));

            UserFilter expected = new UserFilter(null, null, null, null,
                    Set.of(UserRole.TEAM_LEAD), requested.teamId(), null, Set.of(TEAM_LEAD_TEAM_SAME_CAMPUS));
            verify(readModel).filter(eq(expected), eq(PAGE));
        }

        @Test
        @DisplayName("should yield zero eligible teams when the caller has no team")
        void should_yield_no_teams_when_caller_has_no_team() {
            FilterUsersQuery query = new FilterUsersQuery(UserFilter.empty(), PAGE, true, null);

            sut.handle(query);

            UserFilter expected = new UserFilter(null, null, null, null, Set.of(UserRole.TEAM_LEAD), null, null, Set.of());
            verify(readModel).filter(eq(expected), eq(PAGE));
        }

        @Test
        @DisplayName("should yield zero eligible teams when the caller's own campus can't be resolved")
        void should_yield_no_teams_when_callers_campus_is_unresolvable() {
            when(teamService.getTeamHierarchy(CALLER_TEAM_ID.toString())).thenReturn(Optional.empty());

            sut.handle(changeLeadQueryWith(UserFilter.empty()));

            UserFilter expected = new UserFilter(null, null, null, null, Set.of(UserRole.TEAM_LEAD), null, null, Set.of());
            verify(readModel).filter(eq(expected), eq(PAGE));
        }

        @Test
        @DisplayName("should never resolve TEAM_LEAD candidate teams when the caller's own campus can't be resolved")
        void should_short_circuit_when_callers_campus_is_unresolvable() {
            when(teamService.getTeamHierarchy(CALLER_TEAM_ID.toString())).thenReturn(Optional.empty());

            sut.handle(changeLeadQueryWith(UserFilter.empty()));

            org.mockito.Mockito.verify(readModel, org.mockito.Mockito.never()).findDistinctTeamIdsByRole(any());
        }
    }
}
