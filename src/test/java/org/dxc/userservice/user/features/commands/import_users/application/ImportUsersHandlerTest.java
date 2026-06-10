package org.dxc.userservice.user.features.commands.import_users.application;

import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.user.features.commands.create_user.application.CreateUserCommand;
import org.dxc.userservice.user.features.commands.create_user.application.port.in.ICreateUserHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("ImportUsersHandler")
class ImportUsersHandlerTest {

    // =========================================================================
    // Collaborators & SUT
    // =========================================================================

    private ICreateUserHandler  createUserHandler;
    private ImportUsersHandler  sut;

    private static final UUID REQUESTER_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-aaaaaaaaaaaa");
    private static final UUID USER_ID_1    = UUID.fromString("11111111-0000-0000-0000-000000000000");
    private static final UUID USER_ID_2    = UUID.fromString("22222222-0000-0000-0000-000000000000");
    private static final UUID USER_ID_3    = UUID.fromString("33333333-0000-0000-0000-000000000000");

    @BeforeEach
    void setUp() {
        createUserHandler = mock(ICreateUserHandler.class);
        sut = new ImportUsersHandler(createUserHandler);
    }

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static UserImportRow validRow(int index, String email) {
        return new UserImportRow(index, "Alice", "Durand", email, "+33612345678", "1990-05-15");
    }

    private static ImportUsersCommand commandWith(UserImportRow... rows) {
        return new ImportUsersCommand(REQUESTER_ID, List.of(rows));
    }

    // =========================================================================
    // Happy path — all rows succeed
    // =========================================================================

    @Nested
    @DisplayName("When all rows are valid")
    class WhenAllRowsSucceed {

        @BeforeEach
        void stubHandler() {
            when(createUserHandler.handle(any()))
                    .thenReturn(USER_ID_1)
                    .thenReturn(USER_ID_2);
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
        @DisplayName("should return succeeded list containing all created UUIDs")
        void should_return_all_succeeded_uuids() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            assertThat(result.succeeded()).containsExactly(USER_ID_1, USER_ID_2);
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
        @DisplayName("should call createUserHandler once per row")
        void should_call_create_user_handler_once_per_row() {
            sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com")));

            verify(createUserHandler, times(2)).handle(any(CreateUserCommand.class));
        }

        @Test
        @DisplayName("should build CreateUserCommand with the requester id from the command")
        void should_forward_requester_id_to_create_user_command() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<CreateUserCommand> captor =
                    ArgumentCaptor.forClass(CreateUserCommand.class);

            sut.handle(commandWith(validRow(1, "alice@example.com")));

            verify(createUserHandler).handle(captor.capture());
            assertThat(captor.getValue().requesterId()).isEqualTo(REQUESTER_ID);
        }

        @Test
        @DisplayName("should build CreateUserCommand with the email from the row")
        void should_forward_email_to_create_user_command() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<CreateUserCommand> captor =
                    ArgumentCaptor.forClass(CreateUserCommand.class);

            sut.handle(commandWith(validRow(1, "alice@example.com")));

            verify(createUserHandler).handle(captor.capture());
            assertThat(captor.getValue().email().value()).isEqualTo("alice@example.com");
        }
    }

    // =========================================================================
    // Partial failure — some rows fail
    // =========================================================================

    @Nested
    @DisplayName("When some rows fail")
    class WhenSomeRowsFail {

        @BeforeEach
        void stubHandler() {
            when(createUserHandler.handle(any()))
                    .thenReturn(USER_ID_1)
                    .thenThrow(new DuplicateResourceException("User", "bob@example.com"))
                    .thenReturn(USER_ID_3);
        }

        @Test
        @DisplayName("should continue processing after a row failure — non-aborting")
        void should_continue_after_row_failure() {
            ImportUsersResult result = sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com"),
                    validRow(3, "charlie@example.com")));

            assertThat(result.succeeded()).containsExactly(USER_ID_1, USER_ID_3);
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
        @DisplayName("should still call createUserHandler for every row even after a failure")
        void should_call_handler_for_every_row_even_after_failure() {
            sut.handle(commandWith(
                    validRow(1, "alice@example.com"),
                    validRow(2, "bob@example.com"),
                    validRow(3, "charlie@example.com")));

            verify(createUserHandler, times(3)).handle(any());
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
            when(createUserHandler.handle(any()))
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
    // Domain validation failure — VO construction throws before handler call
    // =========================================================================

    @Nested
    @DisplayName("When a row contains invalid domain data")
    class WhenRowHasInvalidDomainData {

        @Test
        @DisplayName("invalid birthday format → recorded as failure, handler never called")
        void should_record_failure_when_birthday_is_invalid() {
            UserImportRow badRow = new UserImportRow(
                    1, "Alice", "Durand", "alice@example.com", "+33612345678", "not-a-date");

            ImportUsersResult result = sut.handle(commandWith(badRow));

            assertThat(result.failed()).hasSize(1);
            assertThat(result.failed().get(0).rowIndex()).isEqualTo(1);
            verify(createUserHandler, never()).handle(any());
        }

        @Test
        @DisplayName("invalid email format → recorded as failure, handler never called")
        void should_record_failure_when_email_is_invalid() {
            UserImportRow badRow = new UserImportRow(
                    1, "Alice", "Durand", "not-an-email", "+33612345678", "1990-05-15");

            ImportUsersResult result = sut.handle(commandWith(badRow));

            assertThat(result.failed()).hasSize(1);
            verify(createUserHandler, never()).handle(any());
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
            ImportUsersResult result = sut.handle(
                    new ImportUsersCommand(REQUESTER_ID, List.of()));

            assertThat(result.total()).isZero();
            assertThat(result.succeeded()).isEmpty();
            assertThat(result.failed()).isEmpty();
            verifyNoInteractions(createUserHandler);
        }
    }
}
