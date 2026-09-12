package org.dxc.userservice.user.domain.entities;

import org.dxc.userservice.shared.domain.entities.AggregateRoot;
import org.dxc.userservice.shared.domain.exceptions.InvalidEntityStateTransitionException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.enums.UserStatus;
import org.dxc.userservice.user.domain.events.*;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.*;

/**
 * Aggregate Root for the User bounded context.
 *
 * <p>Invariants enforced here:
 * <ul>
 *   <li>Email can be changed only through {@link #updateProfile}, and only by an
 *       admin operation — cross-aggregate uniqueness and identity-provider
 *       synchronization are enforced by the application handler.</li>
 *   <li>Status transitions follow a strict FSM enforced by {@code requireStatus}.</li>
 *   <li>A role cannot be assigned twice — the domain rejects duplicate assignments.</li>
 *   <li>A role cannot be revoked if the user does not hold it.</li>
 *   <li>Domain events are accumulated internally and pulled atomically via
 *       {@link #pullDomainEvents()} after each command.</li>
 *   <li>No Spring, no Lombok, no Jakarta annotations — this class is 100% framework-free.</li>
 * </ul>
 *
 * <h3>Construction</h3>
 * <p>New users are created via the Step Builder returned by {@link #createUserBuilder()}.
 * The Step Builder enforces at compile time that all mandatory fields are provided
 * before {@code build()} can be called. Reconstitution from persistence is done
 * via {@link #reconstitute(UUID, ExternalAuthId, FirstName, LastName, Email, PhoneNumber,
 * Birthday, UserStatus, Set, Instant, TeamId, Instant, String)}.
 *
 * <h3>Keycloak synchronization</h3>
 * <p>The domain does NOT call Keycloak directly. Instead, it raises domain events
 * ({@link UserCreatedEvent}, {@link RoleAssignedEvent}, etc.) that are picked up by
 * the application layer. The Handler is responsible for calling the Keycloak adapter
 * BEFORE saving the aggregate to ensure consistency.
 */
public final class User extends AggregateRoot<UUID> {

    // ── Identity ──────────────────────────────────────────────────────────────
    private final Instant createdAt;

    // ── Keycloak link — set once after Keycloak registration ─────────────────
    private ExternalAuthId externalAuthId;

    // ── Mutable state — domain-method access only, no public setters ──────────
    private Email email;
    private FirstName firstName;
    private LastName lastName;
    private Birthday birthday;
    private PhoneNumber phone;
    private UserStatus status;

    // ── Team assignment — optional cross-service reference ───────────────────
    private TeamId teamId;

    // ── Soft delete — null means not deleted ──────────────────────────────────
    private Instant deletedAt;

    // ── Profile picture — storage key in object storage, null means none ─────
    private String profilePicturePath;

    // ── Roles — managed via assignRole / revokeRole ───────────────────────────
    private final Set<UserRole> roles;

    // =========================================================================
    // Constructors — private, only accessed via static factory methods
    // =========================================================================

    /**
     * Creation constructor — called by the Step Builder.
     * Generates a new UUID, sets status to ACTIVE, stamps createdAt.
     * Raises {@link UserCreatedEvent}.
     *
     * <p>{@code externalAuthId} is supplied upfront (returned by the IdP before this
     * constructor is called) so the aggregate is complete in a single save.
     */
    private User(ExternalAuthId externalAuthId,
                 FirstName firstName,
                 LastName lastName,
                 Email email,
                 PhoneNumber phone,
                 Birthday birthday,
                 TeamId teamId) {
        super(UUID.randomUUID());
        this.externalAuthId = externalAuthId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
        this.teamId = teamId;
        this.status = UserStatus.ACTIVE;
        this.roles = new HashSet<>();
        this.createdAt = Instant.now();

        raiseDomainEvents(new UserCreatedEvent(
                this.id,
                this.externalAuthId.value(),
                this.firstName.value(),
                this.lastName.value(),
                this.email.value(),
                this.phone.value(),
                this.birthday.value(),
                this.createdAt));
    }

    /**
     * Reconstitution constructor — called exclusively by the infrastructure mapper.
     * Restores full aggregate state from persistence. No events are raised.
     */
    private User(UUID id,
                 ExternalAuthId externalAuthId,
                 FirstName firstName,
                 LastName lastName,
                 Email email,
                 PhoneNumber phone,
                 Birthday birthday,
                 UserStatus status,
                 Set<UserRole> roles,
                 Instant createdAt,
                 TeamId teamId,
                 Instant deletedAt,
                 String profilePicturePath) {
        super(id);
        this.externalAuthId = externalAuthId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
        this.status = status;
        this.roles = new HashSet<>(roles);
        this.createdAt = createdAt;
        this.teamId = teamId;
        this.deletedAt = deletedAt;
        this.profilePicturePath = profilePicturePath;
    }

    // =========================================================================
    // Static factory methods
    // =========================================================================

    /**
     * Entry point for creating a new User.
     * Returns the first Step of the Step Builder — compile-time enforcement
     * of all mandatory fields before {@code build()} is reachable.
     *
     * <p>Usage:
     * <pre>{@code
     * User user = User.createUserBuilder()
     *     .firstName(FirstName.of("Fatima"))
     *     .lastName(LastName.of("Zahrae"))
     *     .email(Email.of("fatima@example.com"))
     *     .phone(PhoneNumber.of("+212600000000"))
     *     .birthday(Birthday.of(LocalDate.of(1995, 3, 15)))
     *     .build();
     * }</pre>
     */
    public static FirstNameStep createUserBuilder() {
        return new CreateUserSteps();
    }

    /**
     * Reconstitutes a User from its persisted state.
     * Called exclusively by the JPA mapper — never by domain or application code.
     * No domain events are raised during reconstitution.
     */
    public static User reconstitute(UUID id,
                                    ExternalAuthId externalAuthId,
                                    FirstName firstName,
                                    LastName lastName,
                                    Email email,
                                    PhoneNumber phone,
                                    Birthday birthday,
                                    UserStatus status,
                                    Set<UserRole> roles,
                                    Instant createdAt,
                                    TeamId teamId,
                                    Instant deletedAt,
                                    String profilePicturePath) {
        return new User(id, externalAuthId, firstName, lastName, email,
                phone, birthday, status, roles, createdAt, teamId, deletedAt, profilePicturePath);
    }

    // =========================================================================
    // Domain operations — lifecycle
    // =========================================================================

    /**
     * Activates an inactive user account.
     * Raises {@link UserActivatedEvent} — the adapter listens and enables
     * the Keycloak account.
     *
     * @throws InvalidEntityStateTransitionException if user is already ACTIVE
     */
    public void activate() {
        requireStatus("activate", UserStatus.INACTIVE);
        this.status = UserStatus.ACTIVE;
        raiseDomainEvents(new UserActivatedEvent(this.id, this.externalAuthId.value(), Instant.now()));
    }

    /**
     * Deactivates an active user account.
     * Raises {@link UserDeactivatedEvent} — the adapter listens and disables
     * the Keycloak account so the user cannot authenticate.
     *
     * @throws InvalidEntityStateTransitionException if user is already INACTIVE
     */
    public void deactivate() {
        requireStatus("deactivate", UserStatus.ACTIVE);
        this.status = UserStatus.INACTIVE;
        raiseDomainEvents(new UserDeactivatedEvent(this.id, this.externalAuthId.value(), Instant.now()));
    }

    /**
     * Signals that an admin has requested a password reset for this user.
     * Only ACTIVE users are eligible — a deactivated account cannot receive a reset link.
     * Raises {@link PasswordResetRequestedEvent}.
     *
     * @throws InvalidEntityStateTransitionException if the user is not ACTIVE
     */
    public void requestPasswordReset() {
        requireStatus("requestPasswordReset", UserStatus.ACTIVE);
        raiseDomainEvents(new PasswordResetRequestedEvent(this.id, this.externalAuthId.value(), Instant.now()));
    }

    /**
     * Soft-deletes the user account.
     * Status transitions to DELETED — the row is kept for audit trail.
     * Raises {@link UserDeletedEvent}.
     *
     * @throws InvalidEntityStateTransitionException if user is already DELETED
     */
    public void delete() {
        requireStatusNot("delete", UserStatus.DELETED);
        this.status = UserStatus.DELETED;
        this.deletedAt = Instant.now();
        raiseDomainEvents(new UserDeletedEvent(this.id, this.externalAuthId.value(), Instant.now()));
    }

    public void restore() {
        if (this.deletedAt == null)
            throw new InvalidEntityStateTransitionException(
                    "Operation [restore] cannot be applied — user is not deleted.");
        this.status = UserStatus.ACTIVE;
        this.deletedAt = null;
    }

    // =========================================================================
    // Domain operations — profile update
    // =========================================================================

    /**
     * Updates the user's mutable profile fields.
     * Only non-null arguments are applied — null means "no change".
     *
     * <p>Email uniqueness across users and identity-provider synchronization
     * (including re-verification) are the responsibility of the application
     * handler — the aggregate only records the new value.
     *
     * @param newFirstName updated first name, or null to keep current
     * @param newLastName  updated last name, or null to keep current
     * @param newEmail     updated email, or null to keep current
     * @param newPhone     updated phone number, or null to keep current
     * @param newBirthday  updated birthday, or null to keep current
     * @param newTeamId    updated team assignment, or null to keep current
     * @return {@code true} if the email changed (the handler must then sync the
     *         identity provider and trigger re-verification), {@code false} otherwise
     */
    public boolean updateProfile(FirstName newFirstName,
                                 LastName newLastName,
                                 Email newEmail,
                                 PhoneNumber newPhone,
                                 Birthday newBirthday,
                                 TeamId newTeamId) {
        requireStatusNot("updateProfile", UserStatus.DELETED);
        boolean changed = false;
        boolean emailChanged = false;
        if (newFirstName != null) { this.firstName = newFirstName; changed = true; }
        if (newLastName  != null) { this.lastName  = newLastName;  changed = true; }
        if (newEmail != null && !newEmail.equals(this.email)) {
            this.email = newEmail;
            changed = true;
            emailChanged = true;
        }
        if (newPhone     != null) { this.phone     = newPhone;     changed = true; }
        if (newBirthday  != null) { this.birthday  = newBirthday;  changed = true; }
        if (newTeamId    != null) { this.teamId    = newTeamId;    changed = true; }
        if (!changed) return false;

        raiseDomainEvents(new UserUpdatedEvent(
                this.id,
                this.firstName.value(),
                this.lastName.value(),
                this.email.value(),
                this.phone.value(),
                this.birthday.value(),
                Instant.now()));

        return emailChanged;
    }

    // =========================================================================
    // Domain operations — profile picture
    // =========================================================================

    /**
     * Sets (or replaces) the storage key of the user's profile picture.
     * The caller is responsible for uploading the file to object storage
     * beforehand and deleting the previous object, if any, afterward —
     * this method only records the resulting storage key.
     *
     * @param storagePath the object-storage key returned by the upload
     * @throws InvalidEntityStateTransitionException if the user is DELETED
     */
    public void setProfilePicture(String storagePath) {
        requireStatusNot("setProfilePicture", UserStatus.DELETED);
        this.profilePicturePath = storagePath;
    }

    /**
     * Clears the profile picture reference. The caller is responsible for
     * deleting the underlying object from storage.
     */
    public void removeProfilePicture() {
        this.profilePicturePath = null;
    }

    // =========================================================================
    // Domain operations — role management
    // =========================================================================

    /**
     * Assigns a Keycloak realm role to this user.
     * Raises {@link RoleAssignedEvent} — the adapter calls the Keycloak Admin API
     * to synchronize the role assignment in the realm.
     *
     * <p>{@code ADMIN} is exclusive: a user cannot hold {@code ADMIN} alongside any
     * other role. Assigning {@code ADMIN} while other roles are held, or assigning
     * any other role while {@code ADMIN} is held, is rejected — the caller must
     * revoke the conflicting role(s) first.
     *
     * @param role the role to assign
     * @throws InvalidEntityStateTransitionException if the user already holds this role,
     *                                               if the account is INACTIVE, or if
     *                                               assigning this role would combine
     *                                               ADMIN with another role
     */
    public void assignRole(UserRole role) {
        requireStatus("assignRole", UserStatus.ACTIVE);
        if (roles.contains(role))
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] already holds role [" + role + "].");
        if (role == UserRole.ADMIN && !roles.isEmpty())
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] cannot be granted ADMIN while holding other roles " + roles
                            + " — ADMIN is exclusive. Revoke the other role(s) first.");
        if (role != UserRole.ADMIN && roles.contains(UserRole.ADMIN))
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] holds ADMIN and cannot be granted additional roles — "
                            + "ADMIN is exclusive. Revoke ADMIN first.");
        roles.add(role);
        raiseDomainEvents(new RoleAssignedEvent(this.id, this.externalAuthId.value(), role, Instant.now()));
    }

    /**
     * Revokes a Keycloak realm role from this user.
     * Raises {@link RoleRevokedEvent} — the adapter calls the Keycloak Admin API
     * to synchronize the revocation in the realm.
     *
     * @param role the role to revoke
     * @throws InvalidEntityStateTransitionException if the user does not hold this role
     */
    public void revokeRole(UserRole role) {
        if (!roles.contains(role))
            throw new InvalidEntityStateTransitionException(
                    "User [" + this.id + "] does not hold role [" + role + "]. Cannot revoke.");
        roles.remove(role);
        raiseDomainEvents(new RoleRevokedEvent(this.id, this.externalAuthId.value(), role, Instant.now()));
    }

    // =========================================================================
    // Guards
    // =========================================================================

    private void requireStatus(String operation, UserStatus required) {
        if (this.status != required)
            throw new InvalidEntityStateTransitionException(
                    "Operation [" + operation + "] requires status [" + required
                            + "] but current status is [" + this.status + "].");
    }

    private void requireStatusNot(String operation, UserStatus forbidden) {
        if (this.status == forbidden)
            throw new InvalidEntityStateTransitionException(
                    "Operation [" + operation + "] cannot be applied when status is ["
                            + forbidden + "].");
    }

    // =========================================================================
    // Getters — read-only access, no setters
    // =========================================================================

    public UUID getId() {
        return id;
    }

    public ExternalAuthId getExternalAuthId() {
        return externalAuthId;
    }

    public FirstName getFirstName() {
        return firstName;
    }

    public LastName getLastName() {
        return lastName;
    }

    public Email getEmail() {
        return email;
    }

    public PhoneNumber getPhone() {
        return phone;
    }

    public Birthday getBirthday() {
        return birthday;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns an unmodifiable view of the user's roles.
     * Mutations must go through {@link #assignRole} / {@link #revokeRole}.
     */
    public Set<UserRole> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public TeamId getTeamId() {
        return teamId;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public String getProfilePicturePath() {
        return profilePicturePath;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public boolean hasRole(UserRole role) {
        return roles.contains(role);
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    // =========================================================================
    // Step Builder — compile-time enforcement of all mandatory fields
    // =========================================================================

    public interface FirstNameStep {
        LastNameStep firstName(FirstName firstName);
    }

    public interface LastNameStep {
        EmailStep lastName(LastName lastName);
    }

    public interface EmailStep {
        PhoneStep email(Email email);
    }

    public interface PhoneStep {
        BirthdayStep phone(PhoneNumber phone);
    }

    public interface BirthdayStep {
        ExternalAuthIdStep birthday(Birthday birthday);
    }

    public interface ExternalAuthIdStep {
        TerminalStep externalAuthId(ExternalAuthId externalAuthId);
    }

    public interface TerminalStep {
        TerminalStep teamId(TeamId teamId);
        User build();
    }

    public static final class CreateUserSteps
            implements FirstNameStep, LastNameStep, EmailStep, PhoneStep,
                       BirthdayStep, ExternalAuthIdStep, TerminalStep {

        private FirstName firstName;
        private LastName lastName;
        private Email email;
        private PhoneNumber phone;
        private Birthday birthday;
        private ExternalAuthId externalAuthId;
        private TeamId teamId;

        @Override
        public LastNameStep firstName(FirstName firstName) {
            this.firstName = firstName;
            return this;
        }

        @Override
        public EmailStep lastName(LastName lastName) {
            this.lastName = lastName;
            return this;
        }

        @Override
        public PhoneStep email(Email email) {
            this.email = email;
            return this;
        }

        @Override
        public BirthdayStep phone(PhoneNumber phone) {
            this.phone = phone;
            return this;
        }

        @Override
        public ExternalAuthIdStep birthday(Birthday birthday) {
            this.birthday = birthday;
            return this;
        }

        @Override
        public TerminalStep externalAuthId(ExternalAuthId externalAuthId) {
            this.externalAuthId = externalAuthId;
            return this;
        }

        @Override
        public TerminalStep teamId(TeamId teamId) {
            this.teamId = teamId;
            return this;
        }

        @Override
        public User build() {
            return new User(externalAuthId, firstName, lastName, email, phone, birthday, teamId);
        }
    }
}