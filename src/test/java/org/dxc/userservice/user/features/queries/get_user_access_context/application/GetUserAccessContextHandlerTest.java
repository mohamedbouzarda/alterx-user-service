package org.dxc.userservice.user.features.queries.get_user_access_context.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.features.queries.get_user_access_context.application.port.out.IGetUserAccessContextReadModel;
import org.dxc.userservice.user.features.queries.shared.dto.UserAccessContextResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("GetUserAccessContextHandler")
class GetUserAccessContextHandlerTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID TEAM_ID = UUID.randomUUID();
    private static final UUID CAMPUS_ID = UUID.randomUUID();

    private IGetUserAccessContextReadModel readModel;
    private ITeamService teamService;
    private GetUserAccessContextHandler sut;

    @BeforeEach
    void setUp() {
        readModel = mock(IGetUserAccessContextReadModel.class);
        teamService = mock(ITeamService.class);
        sut = new GetUserAccessContextHandler(readModel, teamService);
    }

    private static TeamHierarchyResponse hierarchyWithCampus(UUID campusId) {
        return new TeamHierarchyResponse(TEAM_ID, "Team", UUID.randomUUID(), "Dept", campusId, "Campus",
                UUID.randomUUID(), "Company", UUID.randomUUID(), "City", UUID.randomUUID(), "Country");
    }

    private void givenExistingTeamLead() {
        when(readModel.findById(USER_ID))
                .thenReturn(Optional.of(new UserAccessContextResponse(USER_ID, true, Set.of("TEAM_LEAD"), null, "keycloak-subject-1")));
    }

    @Test
    @DisplayName("user with a team → access context carries the campus of that team")
    void should_resolve_campus_from_team() {
        givenExistingTeamLead();
        when(readModel.findTeamIdById(USER_ID)).thenReturn(Optional.of(TEAM_ID));
        when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.of(hierarchyWithCampus(CAMPUS_ID)));

        Optional<UserAccessContextResponse> result = sut.handle(new GetUserAccessContextQuery(USER_ID));

        assertThat(result).isPresent();
        assertThat(result.get().campusId()).isEqualTo(CAMPUS_ID);
        assertThat(result.get().authId()).isEqualTo("keycloak-subject-1");
        assertThat(result.get().active()).isTrue();
        assertThat(result.get().roles()).containsExactly("TEAM_LEAD");
    }

    @Test
    @DisplayName("user without a team → campus is null and org-service is not called")
    void should_return_null_campus_when_user_has_no_team() {
        givenExistingTeamLead();
        when(readModel.findTeamIdById(USER_ID)).thenReturn(Optional.empty());

        Optional<UserAccessContextResponse> result = sut.handle(new GetUserAccessContextQuery(USER_ID));

        assertThat(result).isPresent();
        assertThat(result.get().campusId()).isNull();
        verifyNoInteractions(teamService);
    }

    @Test
    @DisplayName("team that org-service cannot resolve → campus is null (fail closed for callers)")
    void should_return_null_campus_when_team_cannot_be_resolved() {
        givenExistingTeamLead();
        when(readModel.findTeamIdById(USER_ID)).thenReturn(Optional.of(TEAM_ID));
        when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.empty());

        Optional<UserAccessContextResponse> result = sut.handle(new GetUserAccessContextQuery(USER_ID));

        assertThat(result).isPresent();
        assertThat(result.get().campusId()).isNull();
    }

    @Test
    @DisplayName("unknown user → empty, nothing resolved")
    void should_return_empty_for_unknown_user() {
        when(readModel.findById(USER_ID)).thenReturn(Optional.empty());

        assertThat(sut.handle(new GetUserAccessContextQuery(USER_ID))).isEmpty();
        verifyNoInteractions(teamService);
    }
}
