package org.dxc.userservice.user.adapter.out.identity;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;

/**
 * Output port — contract for identity provider operations.
 *
 * <p>The application layer depends on this interface, never on the
 * concrete implementation. Swapping the identity provider means
 * providing a new implementation — zero changes to handlers or domain.
 */
public interface IIdentityProviderPort {

    ExternalAuthId createUser(FirstName firstName, LastName lastName,
                              Email email, String temporaryPassword);

    void enableUser(ExternalAuthId externalAuthId);

    void disableUser(ExternalAuthId externalAuthId);

    void assignRole(ExternalAuthId externalAuthId, UserRole role);

    void revokeRole(ExternalAuthId externalAuthId, UserRole role);

    void updateProfile(ExternalAuthId externalAuthId, FirstName firstName, LastName lastName);

    /**
     * Resets the user's password to a new temporary one.
     * The identity provider forces the user to change it on next login.
     *
     * @param externalAuthId    the IdP subject UUID
     * @param temporaryPassword the new temporary password
     */
    void resetPassword(ExternalAuthId externalAuthId, String temporaryPassword);

    /**
     * Permanently deletes the user account from the identity provider.
     * Called by DeleteUserHandler after soft-deleting in the DB.
     *
     * @param externalAuthId the IdP subject UUID
     */
    void deleteUser(ExternalAuthId externalAuthId);
}