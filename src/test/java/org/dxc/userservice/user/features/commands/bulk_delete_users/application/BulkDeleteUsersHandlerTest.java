package org.dxc.userservice.user.features.commands.bulk_delete_users.application;

import org.dxc.userservice.shared.application.ports.out.IEventPublisher;
import org.dxc.userservice.user.application.port.out.IIdentityProviderPort;
import org.dxc.userservice.user.domain.entities.User;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.repository.IUserRepository;
import org.dxc.userservice.user.domain.valueobjects.Birthday;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.dxc.userservice.user.domain.valueobjects.PhoneNumber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("BulkDeleteUsersHandler")
class BulkDeleteUsersHandlerTest {

    private IUserRepository       userRepository;
    private IIdentityProviderPort identityProviderPort;
    private IEventPublisher       eventPublisher;
    private TransactionTemplate   transactionTemplate;
    private BulkDeleteUsersHandler sut;

    private static final FirstName   FIRST_NAME = FirstName.of("Fatima");
    private static final LastName    LAST_NAME  = LastName.of("Zahrae");
    private static final PhoneNumber PHONE      = PhoneNumber.of("+212600000000");
    private static final Birthday    BIRTHDAY   = Birthday.of(LocalDate.of(1995, 6, 15));

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        userRepository       = mock(IUserRepository.class);
        identityProviderPort = mock(IIdentityProviderPort.class);
        eventPublisher       = mock(IEventPublisher.class);
        transactionTemplate  = mock(TransactionTemplate.class);

        // Execute the callback inline — simulates commit without a real datasource
        doAnswer(inv -> {
            Consumer<TransactionStatus> cb = inv.getArgument(0);
            cb.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());

        sut = new BulkDeleteUsersHandler(userRepository, identityProviderPort, eventPublisher, transactionTemplate);
    }

    // ── Fixtures ──────────────────────────────────────────────────────────────

    private static BulkDeleteUsersCommand commandWith(UUID... ids) {
        return new BulkDeleteUsersCommand(List.of(ids), null);
    }

    private static BulkDeleteUsersCommand commandWith(UUID callerId, List<UUID> ids) {
        return new BulkDeleteUsersCommand(ids, callerId);
    }

    private User activeUser(UUID id, ExternalAuthId externalAuthId) {
        return User.reconstitute(
                id, externalAuthId,
                FIRST_NAME, LAST_NAME, Email.of(id + "@dxc.com"), PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null, null
        );
    }

    // =========================================================================
    // Happy path — all IDs succeed
    // =========================================================================

    @Nested
    @DisplayName("When all user IDs are deletable")
    class WhenAllSucceed {

        private final UUID id1 = UUID.randomUUID();
        private final UUID id2 = UUID.randomUUID();
        private final ExternalAuthId auth1 = ExternalAuthId.of(UUID.randomUUID().toString());
        private final ExternalAuthId auth2 = ExternalAuthId.of(UUID.randomUUID().toString());

        @BeforeEach
        void stub() {
            when(userRepository.findById(id1)).thenReturn(Optional.of(activeUser(id1, auth1)));
            when(userRepository.findById(id2)).thenReturn(Optional.of(activeUser(id2, auth2)));
        }

        @Test
        @DisplayName("should return total equal to the number of IDs")
        void should_return_correct_total() {
            BulkDeleteUsersResult result = sut.handle(commandWith(id1, id2));

            assertThat(result.total()).isEqualTo(2);
        }

        @Test
        @DisplayName("should return both IDs in the succeeded list, in request order")
        void should_return_succeeded_in_order() {
            BulkDeleteUsersResult result = sut.handle(commandWith(id1, id2));

            assertThat(result.succeeded()).containsExactly(id1, id2);
        }

        @Test
        @DisplayName("should return an empty failed list")
        void should_return_empty_failed_list() {
            BulkDeleteUsersResult result = sut.handle(commandWith(id1, id2));

            assertThat(result.failed()).isEmpty();
        }

        @Test
        @DisplayName("should save each user once")
        void should_save_each_user_once() {
            sut.handle(commandWith(id1, id2));

            verify(userRepository, times(2)).save(any(User.class));
        }

        @Test
        @DisplayName("should disable each user in the identity provider with the correct ExternalAuthId")
        void should_disable_each_user_in_identity_provider() {
            sut.handle(commandWith(id1, id2));

            verify(identityProviderPort).disableUser(auth1);
            verify(identityProviderPort).disableUser(auth2);
        }

        @Test
        @DisplayName("should publish domain events once per user")
        void should_publish_events_once_per_user() {
            sut.handle(commandWith(id1, id2));

            verify(eventPublisher, times(2)).publishAll(any());
        }
    }

    // =========================================================================
    // Partial failure — best-effort, non-aborting
    // =========================================================================

    @Nested
    @DisplayName("When one user ID does not exist")
    class WhenOneUserIsNotFound {

        private final UUID found    = UUID.randomUUID();
        private final UUID notFound = UUID.randomUUID();
        private final ExternalAuthId auth = ExternalAuthId.of(UUID.randomUUID().toString());

        @BeforeEach
        void stub() {
            when(userRepository.findById(found)).thenReturn(Optional.of(activeUser(found, auth)));
            when(userRepository.findById(notFound)).thenReturn(Optional.empty());
        }

        @Test
        @DisplayName("should record the missing user as a failure and still delete the other one")
        void should_continue_after_one_failure() {
            BulkDeleteUsersResult result = sut.handle(commandWith(found, notFound));

            assertThat(result.succeeded()).containsExactly(found);
            assertThat(result.failed()).hasSize(1);
            assertThat(result.failed().get(0).userId()).isEqualTo(notFound);
        }

        @Test
        @DisplayName("should still save and disable the user that was found")
        void should_still_process_the_found_user() {
            sut.handle(commandWith(found, notFound));

            verify(userRepository).save(any(User.class));
            verify(identityProviderPort).disableUser(auth);
        }

        @Test
        @DisplayName("should never call the identity provider for the missing user")
        void should_never_call_identity_provider_for_missing_user() {
            sut.handle(commandWith(found, notFound));

            verify(identityProviderPort, times(1)).disableUser(any());
        }
    }

    // =========================================================================
    // Already-deleted user — domain rejects the transition, recorded as failure
    // =========================================================================

    @Nested
    @DisplayName("When a user is already DELETED")
    class WhenUserIsAlreadyDeleted {

        private final UUID id = UUID.randomUUID();

        @BeforeEach
        void stub() {
            User deleted = User.reconstitute(
                    id, ExternalAuthId.of(UUID.randomUUID().toString()),
                    FIRST_NAME, LAST_NAME, Email.of("deleted@dxc.com"), PHONE, BIRTHDAY,
                    UserStatus.DELETED, Set.of(), Instant.now(), null, Instant.now(), null
            );
            when(userRepository.findById(id)).thenReturn(Optional.of(deleted));
        }

        @Test
        @DisplayName("should record a failure and never save or call the identity provider")
        void should_record_failure_and_never_persist() {
            BulkDeleteUsersResult result = sut.handle(commandWith(id));

            assertThat(result.succeeded()).isEmpty();
            assertThat(result.failed()).hasSize(1);
            verify(userRepository, never()).save(any());
            verify(identityProviderPort, never()).disableUser(any());
        }
    }

    // =========================================================================
    // Edge case — empty ID list
    // =========================================================================

    @Nested
    @DisplayName("When the user ID list is empty")
    class WhenIdListIsEmpty {

        @Test
        @DisplayName("should return total=0, empty succeeded and failed lists")
        void should_return_empty_result_for_empty_id_list() {
            BulkDeleteUsersResult result = sut.handle(new BulkDeleteUsersCommand(List.of(), null));

            assertThat(result.total()).isZero();
            assertThat(result.succeeded()).isEmpty();
            assertThat(result.failed()).isEmpty();
            verifyNoInteractions(identityProviderPort);
        }
    }

    // =========================================================================
    // Self-delete guard — the authenticated caller can never delete themselves,
    // even if their own ID is present in the batch (backend safety net)
    // =========================================================================

    @Nested
    @DisplayName("When the batch includes the caller's own ID")
    class WhenBatchIncludesCaller {

        private final UUID callerId = UUID.randomUUID();
        private final UUID other    = UUID.randomUUID();
        private final ExternalAuthId otherAuth = ExternalAuthId.of(UUID.randomUUID().toString());

        @BeforeEach
        void stub() {
            when(userRepository.findById(other)).thenReturn(Optional.of(activeUser(other, otherAuth)));
        }

        @Test
        @DisplayName("should record the caller's own ID as a failure and still delete the other user")
        void should_exclude_caller_and_process_the_rest() {
            BulkDeleteUsersResult result = sut.handle(commandWith(callerId, List.of(callerId, other)));

            assertThat(result.succeeded()).containsExactly(other);
            assertThat(result.failed()).hasSize(1);
            assertThat(result.failed().get(0).userId()).isEqualTo(callerId);
        }

        @Test
        @DisplayName("should never look up, save, or disable the caller's own account")
        void should_never_touch_callers_own_account() {
            sut.handle(commandWith(callerId, List.of(callerId, other)));

            verify(userRepository, never()).findById(callerId);
            verify(userRepository, times(1)).save(any(User.class));
            verify(identityProviderPort, times(1)).disableUser(any());
            verify(identityProviderPort).disableUser(otherAuth);
        }
    }
}
