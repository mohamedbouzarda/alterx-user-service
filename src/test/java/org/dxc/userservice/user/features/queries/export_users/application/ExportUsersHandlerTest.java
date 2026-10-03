package org.dxc.userservice.user.features.queries.export_users.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;
import org.dxc.userservice.user.features.queries.export_users.application.port.out.IExportUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("ExportUsersHandler")
class ExportUsersHandlerTest {

    private IExportUsersReadModel readModel;
    private ITeamService          teamService;
    private ExportUsersHandler    sut;

    private static final UUID TEAM_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        readModel   = mock(IExportUsersReadModel.class);
        teamService = mock(ITeamService.class);
        sut = new ExportUsersHandler(readModel, teamService);
    }

    private IUserSummaryProjection summaryOf(UUID id, UUID teamId, Set<UserRole> roles) {
        IUserSummaryProjection projection = mock(IUserSummaryProjection.class);
        when(projection.getId()).thenReturn(id);
        when(projection.getFirstName()).thenReturn("Fatima");
        when(projection.getLastName()).thenReturn("Zahrae");
        when(projection.getEmail()).thenReturn(id + "@dxc.com");
        when(projection.getPhone()).thenReturn("+212600000000");
        when(projection.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(projection.getCreatedAt()).thenReturn(Instant.now());
        when(projection.getTeamId()).thenReturn(teamId);
        when(projection.getRoles()).thenReturn(roles);
        return projection;
    }

    @Nested
    @DisplayName("When the requested IDs all resolve to existing users")
    class WhenAllUsersExist {

        private final UUID id1 = UUID.randomUUID();
        private final UUID id2 = UUID.randomUUID();

        @BeforeEach
        void stub() {
            List<IUserSummaryProjection> summaries = List.of(
                    summaryOf(id1, TEAM_ID, Set.of(UserRole.ADMIN)),
                    summaryOf(id2, null, Set.of()));
            TeamHierarchyResponse hierarchy =
                    new TeamHierarchyResponse(TEAM_ID, "Network", null, null, null, null, null, null, null, null, null, null);

            when(readModel.findByIds(anyList())).thenReturn(summaries);
            when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.of(hierarchy));
        }

        @Test
        @DisplayName("should return one row per user, preserving request order")
        void should_return_rows_in_request_order() {
            List<UserExportRow> rows = sut.handle(new ExportUsersQuery(List.of(id2, id1)));

            assertThat(rows).hasSize(2);
            assertThat(rows.get(0).id()).isEqualTo(id2);
            assertThat(rows.get(1).id()).isEqualTo(id1);
        }

        @Test
        @DisplayName("should resolve the team name via ITeamService")
        void should_resolve_team_name() {
            List<UserExportRow> rows = sut.handle(new ExportUsersQuery(List.of(id1, id2)));

            assertThat(rows.get(0).teamName()).isEqualTo("Network");
            assertThat(rows.get(1).teamName()).isNull();
        }

        @Test
        @DisplayName("should call getTeamHierarchy once per distinct team, not once per user")
        void should_resolve_each_distinct_team_only_once() {
            UUID id3 = UUID.randomUUID();
            List<IUserSummaryProjection> summaries = List.of(
                    summaryOf(id1, TEAM_ID, Set.of()),
                    summaryOf(id3, TEAM_ID, Set.of()));
            when(readModel.findByIds(anyList())).thenReturn(summaries);

            sut.handle(new ExportUsersQuery(List.of(id1, id3)));

            verify(teamService, times(1)).getTeamHierarchy(TEAM_ID.toString());
        }

        @Test
        @DisplayName("should include the user's roles in the row")
        void should_include_roles() {
            List<UserExportRow> rows = sut.handle(new ExportUsersQuery(List.of(id1)));

            assertThat(rows.get(0).roles()).containsExactly(UserRole.ADMIN);
        }
    }

    @Nested
    @DisplayName("When org-service cannot resolve the team")
    class WhenTeamServiceReturnsEmpty {

        private final UUID id = UUID.randomUUID();

        @Test
        @DisplayName("should leave teamName null rather than failing the export")
        void should_leave_team_name_null_when_team_service_returns_empty() {
            List<IUserSummaryProjection> summaries = List.of(summaryOf(id, TEAM_ID, Set.of()));
            when(readModel.findByIds(anyList())).thenReturn(summaries);
            when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.empty());

            List<UserExportRow> rows = sut.handle(new ExportUsersQuery(List.of(id)));

            assertThat(rows).hasSize(1);
            assertThat(rows.get(0).teamName()).isNull();
        }
    }

    @Nested
    @DisplayName("When a requested user no longer exists")
    class WhenUserIsMissing {

        @Test
        @DisplayName("should skip the missing ID and still export the rest — best-effort")
        void should_skip_missing_user() {
            UUID found   = UUID.randomUUID();
            UUID missing = UUID.randomUUID();
            List<IUserSummaryProjection> summaries = List.of(summaryOf(found, null, Set.of()));
            when(readModel.findByIds(anyList())).thenReturn(summaries);

            List<UserExportRow> rows = sut.handle(new ExportUsersQuery(List.of(found, missing)));

            assertThat(rows).hasSize(1);
            assertThat(rows.get(0).id()).isEqualTo(found);
        }
    }

    @Nested
    @DisplayName("When the ID list is empty")
    class WhenIdsIsEmpty {

        @Test
        @DisplayName("should return an empty list without querying anything")
        void should_return_empty_list_for_empty_ids() {
            List<UserExportRow> rows = sut.handle(new ExportUsersQuery(List.of()));

            assertThat(rows).isEmpty();
            verifyNoInteractions(readModel);
            verifyNoInteractions(teamService);
        }
    }
}
