package org.dxc.userservice.user.domain.entities;

import org.dxc.userservice.shared.domain.events.IDomainEvent;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.events.*;
import org.dxc.userservice.user.domain.valueobjects.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("User Aggregate Root")
class UserTest {

    // â”€â”€ Shared fixtures â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private static final FirstName FIRST_NAME = FirstName.of("Fatima");
    private static final LastName LAST_NAME = LastName.of("Zahrae");
    private static final Email EMAIL = Email.of("fatima@example.com");
    private static final PhoneNumber PHONE = PhoneNumber.of("+212600000000");
    private static final Birthday BIRTHDAY = Birthday.of(LocalDate.of(1995, 3, 15));
    private static final ExternalAuthId EXT_ID = ExternalAuthId.of(UUID.randomUUID().toString());

    private static User buildActiveUser() {
        return User.createUserBuilder()
                .firstName(FIRST_NAME)
                .lastName(LAST_NAME)
                .email(EMAIL)
                .phone(PHONE)
                .birthday(BIRTHDAY)
                .externalAuthId(EXT_ID)
                .build();
    }

    private static User reconstituteActiveUser() {
        return User.reconstitute(
                UUID.randomUUID(), EXT_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.ACTIVE, Set.of(), Instant.now(), null, null);
    }

    private static User reconstituteInactiveUser() {
        return User.reconstitute(
                UUID.randomUUID(), EXT_ID,
                FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                UserStatus.INACTIVE, Set.of(), Instant.now(), null, null);
    }

    // =========================================================================
    // createUserBuilder
    // =========================================================================

    @Nested
    @DisplayName("createUserBuilder().build() â€” construction")
    class WhenUserIsCreatedViaBuilder {

        private User sut;

        @BeforeEach
        void setUp() {
            sut = buildActiveUser();
        }

        @Test
        @DisplayName("should generate a non-null UUID as the user identifier")
        void should_generate_a_non_null_uuid_as_the_user_identifier() {
            assertThat(sut.getId()).isNotNull();
        }

        @Test
        @DisplayName("should set status to ACTIVE upon creation")
        void should_set_status_to_active_upon_creation() {
            assertThat(sut.getStatus()).isEqualTo(UserStatus.ACTIVE);
        }

        @Test
        @DisplayName("should set externalAuthId from the value provided in the builder")
        void should_set_external_auth_id_from_builder() {
            assertThat(sut.getExternalAuthId()).isEqualTo(EXT_ID);
        }

        @Test
        @DisplayName("should initialize roles as an empty set")
        void should_initialize_roles_as_an_empty_set() {
            assertThat(sut.getRoles()).isEmpty();
        }

        @Test
        @DisplayName("should stamp a non-null createdAt instant")
        void should_stamp_a_non_null_created_at_instant() {
            assertThat(sut.getCreatedAt()).isNotNull();
        }

        @Test
        @DisplayName("should raise exactly one UserCreatedEvent with correct payload")
        void should_raise_exactly_one_user_created_event_with_correct_payload() {
            List<IDomainEvent> events = sut.pullDomainEvents();

            assertThat(events).hasSize(1);
            UserCreatedEvent event = (UserCreatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getEmail()).isEqualTo(EMAIL.value());
            assertThat(event.getFirstName()).isEqualTo(FIRST_NAME.value());
            assertThat(event.getLastName()).isEqualTo(LAST_NAME.value());
            assertThat(event.getPhone()).isEqualTo(PHONE.value());
            assertThat(event.getBirthday()).isEqualTo(BIRTHDAY.value());
        }
    }

    // =========================================================================
    // reconstitute
    // =========================================================================

    @Nested
    @DisplayName("reconstitute() â€” restoration from persistence")
    class WhenUserIsReconstituted {

        @Test
        @DisplayName("should restore all fields exactly as provided without raising any domain events")
        void should_restore_all_fields_exactly_as_provided_without_raising_any_domain_events() {
            UUID id = UUID.randomUUID();
            Instant created = Instant.now();

            User sut = User.reconstitute(id, EXT_ID, FIRST_NAME, LAST_NAME,
                    EMAIL, PHONE, BIRTHDAY, UserStatus.INACTIVE, Set.of(UserRole.ADMIN), created, null, null);

            assertThat(sut.getId()).isEqualTo(id);
            assertThat(sut.getExternalAuthId()).isEqualTo(EXT_ID);
            assertThat(sut.getStatus()).isEqualTo(UserStatus.INACTIVE);
            assertThat(sut.getRoles()).containsExactly(UserRole.ADMIN);
            assertThat(sut.getCreatedAt()).isEqualTo(created);
            assertThat(sut.pullDomainEvents()).isEmpty();
        }
    }

    // =========================================================================
    // activate
    // =========================================================================

    @Nested
    @DisplayName("activate()")
    class WhenActivate {

        @Test
        @DisplayName("should transition status from INACTIVE to ACTIVE and raise UserActivatedEvent")
        void should_transition_to_active_and_raise_user_activated_event_when_user_is_inactive() {
            User sut = reconstituteInactiveUser();

            sut.activate();

            assertThat(sut.getStatus()).isEqualTo(UserStatus.ACTIVE);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            UserActivatedEvent event = (UserActivatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID.value());
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is already ACTIVE")
        void should_throw_when_user_is_already_active() {
            User sut = reconstituteActiveUser();

            assertThatThrownBy(sut::activate)
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("activate");
        }
    }

    // =========================================================================
    // deactivate
    // =========================================================================

    @Nested
    @DisplayName("deactivate()")
    class WhenDeactivate {

        @Test
        @DisplayName("should transition status from ACTIVE to INACTIVE and raise UserDeactivatedEvent")
        void should_transition_to_inactive_and_raise_user_deactivated_event_when_user_is_active() {
            User sut = reconstituteActiveUser();

            sut.deactivate();

            assertThat(sut.getStatus()).isEqualTo(UserStatus.INACTIVE);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            UserDeactivatedEvent event = (UserDeactivatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID.value());
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is already INACTIVE")
        void should_throw_when_user_is_already_inactive() {
            User sut = reconstituteInactiveUser();

            assertThatThrownBy(sut::deactivate)
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("deactivate");
        }
    }

    // =========================================================================
    // updateProfile
    // =========================================================================

    @Nested
    @DisplayName("updateProfile()")
    class WhenUpdateProfile {

        @Test
        @DisplayName("should update only non-null fields and raise UserUpdatedEvent with the resulting state")
        void should_update_only_non_null_fields_and_raise_user_updated_event() {
            User sut = reconstituteActiveUser();
            FirstName newFirstName = FirstName.of("Nadia");
            PhoneNumber newPhone = PhoneNumber.of("+212700000001");

            sut.updateProfile(newFirstName, null, newPhone, null, null);

            assertThat(sut.getFirstName()).isEqualTo(newFirstName);
            assertThat(sut.getLastName()).isEqualTo(LAST_NAME);   // unchanged
            assertThat(sut.getPhone()).isEqualTo(newPhone);
            assertThat(sut.getBirthday()).isEqualTo(BIRTHDAY);    // unchanged

            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            UserUpdatedEvent event = (UserUpdatedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getFirstName()).isEqualTo(newFirstName.value());
            assertThat(event.getLastName()).isEqualTo(LAST_NAME.value());
            assertThat(event.getPhone()).isEqualTo(newPhone.value());
            assertThat(event.getBirthday()).isEqualTo(BIRTHDAY.value());
        }

        @Test
        @DisplayName("should leave all fields unchanged and raise no event when all arguments are null")
        void should_leave_all_fields_unchanged_and_raise_no_event_when_all_args_are_null() {
            User sut = reconstituteActiveUser();

            sut.updateProfile(null, null, null, null, null);

            assertThat(sut.getFirstName()).isEqualTo(FIRST_NAME);
            assertThat(sut.getLastName()).isEqualTo(LAST_NAME);
            assertThat(sut.getPhone()).isEqualTo(PHONE);
            assertThat(sut.getBirthday()).isEqualTo(BIRTHDAY);
            assertThat(sut.pullDomainEvents()).isEmpty();
        }

        @Test
        @DisplayName("should update all fields when all arguments are non-null")
        void should_update_all_fields_when_all_arguments_are_non_null() {
            User sut = reconstituteActiveUser();
            FirstName newFirst = FirstName.of("Khadija");
            LastName newLast = LastName.of("El Alami");
            PhoneNumber newPhone = PhoneNumber.of("+33612345678");
            Birthday newBirthday = Birthday.of(LocalDate.of(1998, 7, 20));

            sut.updateProfile(newFirst, newLast, newPhone, newBirthday, null);

            assertThat(sut.getFirstName()).isEqualTo(newFirst);
            assertThat(sut.getLastName()).isEqualTo(newLast);
            assertThat(sut.getPhone()).isEqualTo(newPhone);
            assertThat(sut.getBirthday()).isEqualTo(newBirthday);
        }
    }

    // =========================================================================
    // assignRole
    // =========================================================================

    @Nested
    @DisplayName("assignRole()")
    class WhenAssignRole {

        @Test
        @DisplayName("should add the role to the set and raise RoleAssignedEvent when user is ACTIVE and does not hold the role")
        void should_add_role_and_raise_role_assigned_event_when_active_and_role_is_new() {
            User sut = reconstituteActiveUser();

            sut.assignRole(UserRole.ADMIN);

            assertThat(sut.getRoles()).containsExactly(UserRole.ADMIN);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            RoleAssignedEvent event = (RoleAssignedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getRole()).isEqualTo(UserRole.ADMIN);
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID.value());
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user already holds the role")
        void should_throw_when_user_already_holds_the_role() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.ADMIN), Instant.now(), null, null);

            assertThatThrownBy(() -> sut.assignRole(UserRole.ADMIN))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("already holds role");
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is INACTIVE")
        void should_throw_when_user_is_inactive() {
            User sut = reconstituteInactiveUser();

            assertThatThrownBy(() -> sut.assignRole(UserRole.CHANGE_LEAD))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("assignRole");
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when granting ADMIN to a user who already holds another role")
        void should_throw_when_granting_admin_while_holding_another_role() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.CHANGE_LEAD), Instant.now(), null, null);

            assertThatThrownBy(() -> sut.assignRole(UserRole.ADMIN))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("ADMIN is exclusive");
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when granting another role to a user who already holds ADMIN")
        void should_throw_when_granting_another_role_while_holding_admin() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.ADMIN), Instant.now(), null, null);

            assertThatThrownBy(() -> sut.assignRole(UserRole.CHANGE_LEAD))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("ADMIN is exclusive");
        }

        @Test
        @DisplayName("should allow combining two non-ADMIN roles")
        void should_allow_combining_two_non_admin_roles() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.CHANGE_LEAD), Instant.now(), null, null);

            sut.assignRole(UserRole.TEAM_LEAD);

            assertThat(sut.getRoles()).containsExactlyInAnyOrder(UserRole.CHANGE_LEAD, UserRole.TEAM_LEAD);
        }
    }

    // =========================================================================
    // revokeRole
    // =========================================================================

    @Nested
    @DisplayName("revokeRole()")
    class WhenRevokeRole {

        @Test
        @DisplayName("should remove the role and raise RoleRevokedEvent when user holds the role")
        void should_remove_role_and_raise_role_revoked_event_when_user_holds_the_role() {
            User sut = User.reconstitute(
                    UUID.randomUUID(), EXT_ID, FIRST_NAME, LAST_NAME, EMAIL, PHONE, BIRTHDAY,
                    UserStatus.ACTIVE, Set.of(UserRole.TEAM_LEAD), Instant.now(), null, null);

            sut.revokeRole(UserRole.TEAM_LEAD);

            assertThat(sut.getRoles()).doesNotContain(UserRole.TEAM_LEAD);
            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            RoleRevokedEvent event = (RoleRevokedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getRole()).isEqualTo(UserRole.TEAM_LEAD);
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID.value());
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user does not hold the role")
        void should_throw_when_user_does_not_hold_the_role() {
            User sut = reconstituteActiveUser(); // no roles assigned

            assertThatThrownBy(() -> sut.revokeRole(UserRole.ADMIN))
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("does not hold role");
        }
    }

    // =========================================================================
    // requestPasswordReset
    // =========================================================================

    @Nested
    @DisplayName("requestPasswordReset()")
    class WhenRequestPasswordReset {

        @Test
        @DisplayName("should raise PasswordResetRequestedEvent carrying the user's ExternalAuthId when ACTIVE")
        void should_raise_password_reset_requested_event_when_active() {
            User sut = reconstituteActiveUser();

            sut.requestPasswordReset();

            List<IDomainEvent> events = sut.pullDomainEvents();
            assertThat(events).hasSize(1);
            assertThat(events.get(0)).isInstanceOf(PasswordResetRequestedEvent.class);
            PasswordResetRequestedEvent event = (PasswordResetRequestedEvent) events.get(0);
            assertThat(event.getAggregateRootId()).isEqualTo(sut.getId());
            assertThat(event.getExternalAuthId()).isEqualTo(EXT_ID.value());
        }

        @Test
        @DisplayName("should throw InvalidEntityStateTransitionException when user is INACTIVE")
        void should_throw_when_user_is_inactive() {
            User sut = reconstituteInactiveUser();

            assertThatThrownBy(sut::requestPasswordReset)
                    .isInstanceOf(InvalidEntityStateTransitionException.class)
                    .hasMessageContaining("requestPasswordReset");
        }
    }

    // =========================================================================
    // pullDomainEvents
    // =========================================================================

    @Nested
    @DisplayName("pullDomainEvents()")
    class WhenPullDomainEvents {

        @Test
        @DisplayName("should return all accumulated events from multiple operations in order")
        void should_return_all_accumulated_events_from_multiple_operations_in_order() {
            User sut = reconstituteInactiveUser();
            sut.activate();
            sut.assignRole(UserRole.ADMIN);
            sut.updateProfile(FirstName.of("Houda"), null, null, null, null);

            List<IDomainEvent> events = sut.pullDomainEvents();

            assertThat(events).hasSize(3);
            assertThat(events.get(0)).isInstanceOf(UserActivatedEvent.class);
            assertThat(events.get(1)).isInstanceOf(RoleAssignedEvent.class);
            assertThat(events.get(2)).isInstanceOf(UserUpdatedEvent.class);
        }

        @Test
        @DisplayName("should return an empty list on a second pull â€” events are cleared after first pull")
        void should_return_empty_list_on_second_pull_after_events_are_cleared() {
            User sut = reconstituteInactiveUser();
            sut.activate();

            sut.pullDomainEvents(); // first pull â€” clears the store

            assertThat(sut.pullDomainEvents()).isEmpty();
        }

        @Test
        @DisplayName("should return an empty list when no domain operations were performed")
        void should_return_empty_list_when_no_domain_operations_were_performed() {
            User sut = reconstituteActiveUser();

            assertThat(sut.pullDomainEvents()).isEmpty();
        }
    }
}
