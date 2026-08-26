package org.dxc.userservice.user.features.queries.get_user_hierarchy.application;

import org.dxc.userservice.seedwork.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.seedwork.application.ports.out.ITeamService;
import org.dxc.userservice.seedwork.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.features.queries.get_user_hierarchy.application.port.out.IGetUserHierarchyReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserHierarchyResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("GetUserHierarchyHandler")
class GetUserHierarchyHandlerTest {

    private IGetUserHierarchyReadModel readModel;
    private ITeamService               teamService;
    private GetUserHierarchyHandler    sut;

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID TEAM_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final TeamHierarchyResponse HIERARCHY = new TeamHierarchyResponse(
            TEAM_ID,        "Engineering",
            UUID.randomUUID(), "R&D",
            UUID.randomUUID(), "HQ",
            UUID.randomUUID(), "Acme Corp",
            UUID.randomUUID(), "Casablanca",
            UUID.randomUUID(), "Morocco"
    );

    @BeforeEach
    void setUp() {
        readModel   = mock(IGetUserHierarchyReadModel.class);
        teamService = mock(ITeamService.class);
        sut = new GetUserHierarchyHandler(readModel, teamService);
    }

    // =========================================================================
    // Happy path
    // =========================================================================

    @Nested
    @DisplayName("When user has a team and org-service responds")
    class WhenUserHasTeamAndOrgServiceResponds {

        @BeforeEach
        void stub() {
            when(readModel.findTeamIdByUserId(USER_ID)).thenReturn(Optional.of(TEAM_ID));
            when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.of(HIERARCHY));
        }

        @Test
        @DisplayName("should return a UserHierarchyResponse with the correct userId")
        void should_return_response_with_correct_user_id() {
            UserHierarchyResponse result = sut.handle(new GetUserHierarchyQuery(USER_ID));

            assertThat(result.userId()).isEqualTo(USER_ID);
        }

        @Test
        @DisplayName("should return a UserHierarchyResponse with the hierarchy from org-service")
        void should_return_hierarchy_from_org_service() {
            UserHierarchyResponse result = sut.handle(new GetUserHierarchyQuery(USER_ID));

            assertThat(result.hierarchy()).isEqualTo(HIERARCHY);
            assertThat(result.hierarchy().teamName()).isEqualTo("Engineering");
            assertThat(result.hierarchy().companyName()).isEqualTo("Acme Corp");
        }

        @Test
        @DisplayName("should call teamService.getTeamHierarchy with the user's teamId")
        void should_call_org_service_with_team_id() {
            sut.handle(new GetUserHierarchyQuery(USER_ID));

            verify(teamService).getTeamHierarchy(TEAM_ID.toString());
        }
    }

    // =========================================================================
    // User not found
    // =========================================================================

    @Nested
    @DisplayName("When the user does not exist")
    class WhenUserDoesNotExist {

        @BeforeEach
        void stub() {
            when(readModel.findTeamIdByUserId(USER_ID))
                    .thenThrow(new ResourceNotFoundException("User", USER_ID));
        }

        @Test
        @DisplayName("should propagate ResourceNotFoundException from the read model")
        void should_throw_resource_not_found() {
            assertThatThrownBy(() -> sut.handle(new GetUserHierarchyQuery(USER_ID)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should never call org-service when user is not found")
        void should_never_call_org_service_when_user_not_found() {
            try { sut.handle(new GetUserHierarchyQuery(USER_ID)); } catch (ResourceNotFoundException ignored) {}

            verify(teamService, never()).getTeamHierarchy(any());
        }
    }

    // =========================================================================
    // User has no team
    // =========================================================================

    @Nested
    @DisplayName("When the user exists but has no team assigned")
    class WhenUserHasNoTeam {

        @BeforeEach
        void stub() {
            when(readModel.findTeamIdByUserId(USER_ID)).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException mentioning no team is assigned")
        void should_throw_when_user_has_no_team() {
            assertThatThrownBy(() -> sut.handle(new GetUserHierarchyQuery(USER_ID)))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("no team");
        }

        @Test
        @DisplayName("should never call org-service when user has no team")
        void should_never_call_org_service_when_no_team() {
            try { sut.handle(new GetUserHierarchyQuery(USER_ID)); } catch (ResourceNotFoundException ignored) {}

            verify(teamService, never()).getTeamHierarchy(any());
        }
    }

    // =========================================================================
    // org-service fallback (circuit breaker fired)
    // =========================================================================

    @Nested
    @DisplayName("When org-service is unavailable (fallback fires)")
    class WhenOrgServiceUnavailable {

        @BeforeEach
        void stub() {
            when(readModel.findTeamIdByUserId(USER_ID)).thenReturn(Optional.of(TEAM_ID));
            when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException for the team when org-service returns empty")
        void should_throw_when_org_service_returns_empty() {
            assertThatThrownBy(() -> sut.handle(new GetUserHierarchyQuery(USER_ID)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── Mockito helper ────────────────────────────────────────────────────────
    private static <T> T any() {
        return org.mockito.ArgumentMatchers.any();
    }
}
