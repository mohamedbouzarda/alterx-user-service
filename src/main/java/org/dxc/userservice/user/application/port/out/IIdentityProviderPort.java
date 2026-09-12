package org.dxc.userservice.user.application.port.out;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;

import java.util.UUID;

/**
 * Output port — contract for identity provider operations.
 *
 * <p>Belongs to the application layer: handlers depend on this interface,
 * never on the concrete adapter. Swapping the identity provider means
 * providing a new adapter implementation — zero changes to handlers or domain.
 */
public interface IIdentityProviderPort {

    /**
     * Creates a new user in the identity provider without credentials.
     * Required actions {@code VERIFY_EMAIL} and {@code UPDATE_PASSWORD} are set
     * automatically so the user must verify their email and set their own password
     * before they can log in.
     *
     * @return the IdP-assigned subject UUID wrapped in {@link ExternalAuthId}
     */
    ExternalAuthId createUser(FirstName firstName, LastName lastName, Email email);

    /**
     * Sends an "execute actions" email containing links for
     * {@code VERIFY_EMAIL} and {@code UPDATE_PASSWORD}.
     * Called after {@code UserCreatedEvent} or {@code PasswordResetRequestedEvent}.
     */
    void sendAccountSetupEmail(ExternalAuthId externalAuthId);

    /**
     * Sends a {@code VERIFY_EMAIL}-only "execute actions" email — used after an
     * admin changes a user's email address. The user keeps their existing
     * password; only the new address needs confirming.
     */
    void sendEmailVerification(ExternalAuthId externalAuthId);

    void enableUser(ExternalAuthId externalAuthId);

    void disableUser(ExternalAuthId externalAuthId);

    void assignRole(ExternalAuthId externalAuthId, UserRole role);

    void revokeRole(ExternalAuthId externalAuthId, UserRole role);

    /**
     * Synchronizes mutable profile fields to the identity provider.
     * Only non-null arguments are applied. When {@code email} is non-null the
     * IdP account is also marked email-unverified — callers changing the email
     * should follow with {@link #sendEmailVerification}.
     */
    void updateProfile(ExternalAuthId externalAuthId, FirstName firstName, LastName lastName, Email email);

    void setCampusAttribute(ExternalAuthId externalAuthId, UUID campusId);

    /**
     * Permanently deletes the user account from the identity provider.
     */
    void deleteUser(ExternalAuthId externalAuthId);
}
