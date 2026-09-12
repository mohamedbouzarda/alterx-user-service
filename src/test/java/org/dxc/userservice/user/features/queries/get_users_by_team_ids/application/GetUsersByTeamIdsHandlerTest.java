package org.dxc.userservice.user.features.queries.get_users_by_team_ids.application;

import org.dxc.userservice.shared.query.pagination.PageQuery;
import org.dxc.userservice.shared.query.pagination.PageResult;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.get_users_by_team_ids.application.port.out.IGetUsersByTeamIdsReadModel;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("GetUsersByTeamIdsHandler")
class GetUsersByTeamIdsHandlerTest {

    private IGetUsersByTeamIdsReadModel readModel;
    private GetUsersByTeamIdsHandler    sut;

    private static final PageQuery PAGE    = PageQuery.defaultPage();
    private static final UUID      TEAM_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        readModel = mock(IGetUsersByTeamIdsReadModel.class);
        sut = new GetUsersByTeamIdsHandler(readModel, new UserDomainToDto(mock(ProfilePictureUrlResolver.class)));
    }

    private IUserSummaryProjection mockProjection(String firstName) {
        IUserSummaryProjection p = mock(IUserSummaryProjection.class);
        when(p.getId()).thenReturn(UUID.randomUUID());
        when(p.getFirstName()).thenReturn(firstName);
        when(p.getLastName()).thenReturn("Zahrae");
        when(p.getEmail()).thenReturn(firstName.toLowerCase() + "@dxc.com");
        when(p.getPhone()).thenReturn("+212600000000");
        when(p.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(p.getCreatedAt()).thenReturn(Instant.now());
        return p;
    }

    // =========================================================================
    // Guard — null or empty teamIds
    // =========================================================================

    @Nested
    @DisplayName("When teamIds is null or empty")
    class WhenTeamIdsAbsent {

        @Test
        @DisplayName("null teamIds → returns empty PageResult without calling read model")
        void null_teamIds_returns_empty_page() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(null, null, PAGE));

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
            verifyNoInteractions(readModel);
        }

        @Test
        @DisplayName("empty teamIds list → returns empty PageResult without calling read model")
        void empty_teamIds_returns_empty_page() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(List.of(), null, PAGE));

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
            verifyNoInteractions(readModel);
        }

        @Test
        @DisplayName("empty teamIds preserves pagination metadata from query")
        void empty_teamIds_preserves_page_metadata() {
            PageQuery customPage = PageQuery.of(2, 10, null);
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(List.of(), null, customPage));

            assertThat(result.page()).isEqualTo(2);
            assertThat(result.size()).isEqualTo(10);
        }
    }

    // =========================================================================
    // With results
    // =========================================================================

    @Nested
    @DisplayName("When teamIds are provided and users exist")
    class WhenUsersExist {

        private final List<UUID> teamIds = List.of(TEAM_ID);

        @BeforeEach
        void stubReadModel() {
            IUserSummaryProjection p1 = mockProjection("Fatima");
            IUserSummaryProjection p2 = mockProjection("Nadia");
            when(readModel.findByTeamIds(any(), any(), any()))
                    .thenReturn(new PageImpl<>(List.of(p1, p2), PageRequest.of(0, 20), 2));
        }

        @Test
        @DisplayName("should return a non-empty PageResult with the correct item count")
        void should_return_non_empty_page_result() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(teamIds, null, PAGE));

            assertThat(result.content()).hasSize(2);
        }

        @Test
        @DisplayName("should return correct total elements in pagination metadata")
        void should_return_correct_total_elements() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(teamIds, null, PAGE));

            assertThat(result.totalElements()).isEqualTo(2);
        }

        @Test
        @DisplayName("should map projections to UserSummaryResponse with correct field values")
        void should_map_projections_correctly() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(teamIds, null, PAGE));

            assertThat(result.content())
                    .extracting(UserSummaryResponse::email)
                    .containsExactlyInAnyOrder("fatima@dxc.com", "nadia@dxc.com");
        }

        @Test
        @DisplayName("should forward teamIds and role=null to the read model")
        void should_delegate_without_role() {
            sut.handle(new GetUsersByTeamIdsQuery(teamIds, null, PAGE));

            verify(readModel).findByTeamIds(teamIds, null, PAGE);
        }

        @Test
        @DisplayName("should forward teamIds and explicit role to the read model")
        void should_delegate_with_role() {
            sut.handle(new GetUsersByTeamIdsQuery(teamIds, UserRole.CHANGE_LEAD, PAGE));

            verify(readModel).findByTeamIds(eq(teamIds), eq(UserRole.CHANGE_LEAD), any());
        }
    }

    // =========================================================================
    // Empty results from read model
    // =========================================================================

    @Nested
    @DisplayName("When the read model returns no users")
    class WhenNoUsers {

        @BeforeEach
        void stubEmpty() {
            when(readModel.findByTeamIds(any(), any(), any()))
                    .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        }

        @Test
        @DisplayName("should return an empty PageResult")
        void should_return_empty_page_result() {
            PageResult<UserSummaryResponse> result =
                    sut.handle(new GetUsersByTeamIdsQuery(List.of(TEAM_ID), null, PAGE));

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
        }
    }
}
