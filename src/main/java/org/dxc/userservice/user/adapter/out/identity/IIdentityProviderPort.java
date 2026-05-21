package org.dxc.userservice.user.adapter.out.identity;

import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.*;

/**
 * Output port for identity provider operations.
 *
 * <p>The domain and application layer use this port to manage user accounts
 * in the external identity provider (IdP). The concrete implementation is
 * swappable without touching any domain or application code:
 * <ul>
 *   <li>{@code IdentityProviderAdapter} in {@code adapter/out/identity/} — current implementation</li>
 *   <li>Swap the adapter for any other IdP without touching this interface</li>
 * </ul>
 *
 * <p>This port lives in the domain layer intentionally — the domain defines
 * WHAT it needs from an identity provider without knowing HOW it is done.
 *
 * <h3>Failure contract</h3>
 * <p>All methods throw {@code IdentityProviderException} (an
 * {@code AbstractApplicationException}) on IdP-side failures. The Handler
 * lets it propagate — the transaction rolls back and no DB state is persisted.
 */
public interface IIdentityProviderPort {

    /**
     * Creates a new user account in the identity provider.
     *
     * @param firstName user's first name
     * @param lastName  user's last name
     * @param email     user's email — used as the username in the IdP
     * @param password  temporary password (user will be prompted to change it on first login)
     * @return the {@link ExternalAuthId} assigned by the IdP to this user
     */
    ExternalAuthId createUser(FirstName firstName,
                              LastName lastName,
                              Email email,
                              String password);

    /**
     * Enables a previously disabled user account in the identity provider.
     * The user will be able to authenticate again after this call.
     *
     * @param externalAuthId the IdP subject UUID of the user to enable
     */
    void enableUser(ExternalAuthId externalAuthId);

    /**
     * Disables a user account in the identity provider.
     * The user will not be able to authenticate until the account is re-enabled.
     *
     * @param externalAuthId the IdP subject UUID of the user to disable
     */
    void disableUser(ExternalAuthId externalAuthId);

    /**
     * Assigns a role to a user in the identity provider.
     * Future tokens issued for this user will carry the assigned role.
     *
     * @param externalAuthId the IdP subject UUID of the user
     * @param role           the role to assign
     */
    void assignRole(ExternalAuthId externalAuthId, UserRole role);

    /**
     * Revokes a role from a user in the identity provider.
     * Future tokens issued for this user will no longer carry the revoked role.
     *
     * @param externalAuthId the IdP subject UUID of the user
     * @param role           the role to revoke
     */
    void revokeRole(ExternalAuthId externalAuthId, UserRole role);

    /**
     * Permanently deletes a user account from the identity provider.
     * This operation is irreversible.
     *
     * @param externalAuthId the IdP subject UUID of the user to delete
     */
    void deleteUser(ExternalAuthId externalAuthId);
}