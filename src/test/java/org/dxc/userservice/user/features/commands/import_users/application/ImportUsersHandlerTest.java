package org.dxc.userservice.user.features.commands.import_users.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersCommand.UserImportRow;
import org.dxc.userservice.user.features.commands.import_users.application.ImportUsersResult.ImportRowFailure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("ImportUsersHandler")
class ImportUsersHandlerTest {

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private ITeamService          teamService;
    private TransactionTemplate   transactionTemplate;
    private ImportUsersHandler    sut;

    private static final UUID TEAM_ID   = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final UUID CAMPUS_ID = UUID.fromString("40000000-0000-0000-0000-000000000001");

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        teamService          = mock(ITeamService.class);
        transactionTemplate  = mock(TransactionTemplate.class);

        // Execute the callback inline — simulates commit without a real datasource
        when(transactionTemplate.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(mock(TransactionStatus.class));
        });

        sut = new ImportUsersHandler(userRepository, identityProviderPort, eventPublisher,
                teamService, transactionTemplate);
    }

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static UserImportRow validRow(int index, String email) {
        return new UserImportRow(index, "Alice", "Durand", email, "+33612345678", "1990-05-15", null);
    }

    private static UserImportRow rowWithTeam(int index, String email) {
        return new UserImportRow(index, "Alice", "Durand", email, "+33612345678", "1990-05-15",
                TEAM_ID.toString());
    }

    private static ImportUsersCommand commandWith(UserImportRow... rows) {
        return new ImportUsersCommand(List.of(rows));
    }

    private TeamHierarchyResponse hierarchy() {
        return new TeamHierarchyResponse(
                TEAM_ID, "Engineering",
                UUID.randomUUID(), "IT Dept",
                CAMPUS_ID, "HQ Campus",
                UUID.randomUUID(), "AlterX Group",
                UUID.randomUUID(), "Casablanca",
                UUID.randomUUID(), "Morocco"
        );
    }

    // =========================================================================
    // Happy path — all rows succeed, no teamId
    // =========================================================================

    @Nested
    @DisplayName("When all rows are valid")
    class WhenAllRowsSucceed {

        @BeforeEach
        void stub() {
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
        }

        @Test
        @DisplayName("should return total equal to the number of rows")
        void should_return_correct_total() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.total()).isEqualTo(2);
        }

        @Test
        @DisplayName("should return succeeded list with one UUID per row")
        void should_return_all_succeeded_uuids() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.succeeded()).hasSize(2);
            assertThat(result.succeeded()).doesNotContainNull();
        }

        @Test
        @DisplayName("should return empty failed list when all rows succeed")
        void should_return_empty_failed_list() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.failed()).isEmpty();
        }

        @Test
        @DisplayName("should call identityProviderPort.createUser once per row")
        void should_call_idp_once_per_row() {
            sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            verify(identityProviderPort, times(2)).createUser(any(), any(), any());
        }

        @Test
        @DisplayName("should forward the email from the row to identityProviderPort")
        void should_forward_email_to_idp() {
            sut.handle(commandWith(validRow(1, "alice@example.com")));

            verify(identityProviderPort).createUser(any(), any(), eq(Email.of("alice@example.com")));
        }
    }

    // =========================================================================
    // Partial failure — some rows fail
    // =========================================================================

    @Nested
    @DisplayName("When some rows fail")
    class WhenSomeRowsFail {

        @BeforeEach
        void stub() {
            when(userRepository.existsByEmail(Email.of("bob@example.com"))).thenReturn(true);
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
        }

        @Test
        @DisplayName("should continue processing after a row failure — non-aborting")
        void should_continue_after_row_failure() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com"),
                    validRow(3, "charlie@example.com")));

            assertThat(result.succeeded()).hasSize(2);
            assertThat(result.failed()).hasSize(1);
        }

        @Test
        @DisplayName("should record the correct row index in the failure")
        void should_record_correct_row_index_in_failure() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com"),
                    validRow(3, "charlie@example.com")));

            assertThat(result.failed().get(0).rowIndex()).isEqualTo(2);
        }

        @Test
        @DisplayName("should record the exception message as the failure reason")
        void should_record_exception_message_as_reason() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com"),
                    validRow(3, "charlie@example.com")));

            assertThat(result.failed().get(0).reason()).isNotBlank();
        }

        @Test
        @DisplayName("should still call identityProviderPort for non-duplicate rows even after a failure")
        void should_call_idp_for_non_duplicate_rows() {
            sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com"),
                    validRow(3, "charlie@example.com")));

            // bob is blocked at existsByEmail — only alice and charlie reach the IdP
            verify(identityProviderPort, times(2)).createUser(any(), any(), any());
        }
    }

    // =========================================================================
    // All rows fail
    // =========================================================================

    @Nested
    @DisplayName("When all rows fail")
    class WhenAllRowsFail {

        @BeforeEach
        void stubAllFail() {
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenThrow(new RuntimeException("IdP unavailable"));
        }

        @Test
        @DisplayName("should return empty succeeded list")
        void should_return_empty_succeeded_list() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.succeeded()).isEmpty();
        }

        @Test
        @DisplayName("should record one failure per row")
        void should_record_one_failure_per_row() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.failed()).hasSize(2);
        }

        @Test
        @DisplayName("total should still equal the number of submitted rows")
        void total_should_equal_submitted_rows() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.total()).isEqualTo(2);
        }
    }

    // =========================================================================
    // Domain validation failure — VO construction throws before port call
    // =========================================================================

    @Nested
    @DisplayName("When a row contains invalid domain data")
    class WhenRowHasInvalidDomainData {

        @Test
        @DisplayName("invalid birthday format → recorded as failure, port never called")
        void should_record_failure_when_birthday_is_invalid() {
            UserImportRow badRow = new UserImportRow(
                    1, "Alice", "Durand", "alice@example.com", "+33612345678", "not-a-date", null);

            ImportUsersResult result = sut.handle(commandWith(badRow));

            assertThat(result.failed()).hasSize(1);
            assertThat(result.failed().get(0).rowIndex()).isEqualTo(1);
            verify(identityProviderPort, never()).createUser(any(), any(), any());
        }

        @Test
        @DisplayName("invalid email format → recorded as failure, port never called")
        void should_record_failure_when_email_is_invalid() {
            UserImportRow badRow = new UserImportRow(
                    1, "Alice", "Durand", "not-an-email", "+33612345678", "1990-05-15", null);

            ImportUsersResult result = sut.handle(commandWith(badRow));

            assertThat(result.failed()).hasSize(1);
            verify(identityProviderPort, never()).createUser(any(), any(), any());
        }
    }

    // =========================================================================
    // Edge case — empty row list
    // =========================================================================

    @Nested
    @DisplayName("When the row list is empty")
    class WhenRowListIsEmpty {

        @Test
        @DisplayName("should return total=0, empty succeeded and failed lists")
        void should_return_empty_result_for_empty_row_list() {
            ImportUsersResult result = sut.handle(new ImportUsersCommand(List.of()));

            assertThat(result.total()).isZero();
            assertThat(result.succeeded()).isEmpty();
            assertThat(result.failed()).isEmpty();
            verifyNoInteractions(identityProviderPort);
        }
    }

    // =========================================================================
    // teamId provided — campus resolved and synced to Keycloak
    // =========================================================================

    @Nested
    @DisplayName("When a row has a teamId")
    class WhenTeamIdIsProvided {

        @BeforeEach
        void stub() {
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
            when(teamService.getTeamHierarchy(TEAM_ID.toString()))
                    .thenReturn(Optional.of(hierarchy()));
        }

        @Test
        @DisplayName("should call getTeamHierarchy to validate team and resolve campus")
        void should_call_get_team_hierarchy() {
            sut.handle(commandWith(rowWithTeam(1, "alice@example.com")));

            verify(teamService).getTeamHierarchy(TEAM_ID.toString());
        }

        @Test
        @DisplayName("should call setCampusAttribute after creating the user")
        void should_call_set_campus_attribute() {
            sut.handle(commandWith(rowWithTeam(1, "alice@example.com")));

            verify(identityProviderPort).setCampusAttribute(any(), any());
        }

        @Test
        @DisplayName("should record a failure when the team does not exist — non-aborting")
        void should_record_failure_when_team_not_found() {
            when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.empty());

            ImportUsersResult result = sut.handle(commandWith(rowWithTeam(1, "alice@example.com")));

            assertThat(result.failed()).hasSize(1);
            assertThat(result.succeeded()).isEmpty();
        }

        @Test
        @DisplayName("should continue to next row when one row's team is not found")
        void should_continue_after_team_not_found() {
            when(teamService.getTeamHierarchy(TEAM_ID.toString())).thenReturn(Optional.empty());

            ImportUsersResult result = sut.handle(commandWith(
                    rowWithTeam(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.failed()).hasSize(1);
            assertThat(result.succeeded()).hasSize(1);
        }
    }

    // =========================================================================
    // teamId null — no team service call, no campus sync
    // =========================================================================

    @Nested
    @DisplayName("When teamId is null in a row")
    class WhenTeamIdIsNull {

        @BeforeEach
        void stub() {
            when(identityProviderPort.createUser(any(), any(), any()))
                    .thenReturn(ExternalAuthId.of(UUID.randomUUID().toString()));
        }

        @Test
        @DisplayName("should never call teamService when teamId is null")
        void should_not_call_team_service() {
            sut.handle(commandWith(validRow(1, "alice@example.com")));

            verify(teamService, never()).getTeamHierarchy(any());
        }

        @Test
        @DisplayName("should never call setCampusAttribute when teamId is null")
        void should_not_call_set_campus_attribute() {
            sut.handle(commandWith(validRow(1, "alice@example.com")));

            verify(identityProviderPort, never()).setCampusAttribute(any(), any());
        }
    }
}
