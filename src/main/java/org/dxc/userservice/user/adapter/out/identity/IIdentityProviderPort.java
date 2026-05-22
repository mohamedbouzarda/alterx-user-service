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
 * providing a new implementation of this interface — zero changes
 * to handlers, domain, or any other layer.
 *
 * <p>Implemented by {@code KeycloakIdentityProviderAdapter} today.
 * Could be replaced by {@code Auth0IdentityProviderAdapter} or any
 * other implementation without touching this contract.
 */
public interface IIdentityProviderPort {

    /**
     * Creates a new user account in the identity provider.
     * Returns the subject UUID assigned by the IdP.
     *
     * @param firstName         user's first name
     * @param lastName          user's last name
     * @param email             user's email (used as username)
     * @param temporaryPassword temporary password — user must change on first login
     * @return the ExternalAuthId assigned by the identity provider
     */
    ExternalAuthId createUser(FirstName firstName, LastName lastName,
                              Email email, String temporaryPassword);

    /**
     * Enables a previously disabled user account in the identity provider.
     * The user can authenticate again after this call.
     *
     * @param externalAuthId the IdP subject UUID
     */
    void enableUser(ExternalAuthId externalAuthId);

    /**
     * Disables a user account in the identity provider.
     * The user cannot authenticate until re-enabled.
     *
     * @param externalAuthId the IdP subject UUID
     */
    void disableUser(ExternalAuthId externalAuthId);

    /**
     * Assigns a realm role to the user in the identity provider.
     * The role will appear in JWT tokens issued after this call.
     *
     * @param externalAuthId the IdP subject UUID
     * @param role           the role to assign
     */
    void assignRole(ExternalAuthId externalAuthId, UserRole role);

    /**
     * Revokes a realm role from the user in the identity provider.
     * The role will be absent from JWT tokens issued after this call.
     *
     * @param externalAuthId the IdP subject UUID
     * @param role           the role to revoke
     */
    void revokeRole(ExternalAuthId externalAuthId, UserRole role);

    /**
     * Updates the user's display name in the identity provider.
     * Called by UpdateUserHandler after profile changes are persisted.
     *
     * @param externalAuthId the IdP subject UUID
     * @param firstName      updated first name
     * @param lastName       updated last name
     */
    void updateProfile(ExternalAuthId externalAuthId, FirstName firstName, LastName lastName);
}