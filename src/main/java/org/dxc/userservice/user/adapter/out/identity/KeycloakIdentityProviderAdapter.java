package org.dxc.userservice.user.adapter.out.identity;

import jakarta.ws.rs.core.Response;
import org.dxc.userservice.shared.application.exceptions.DuplicateResourceException;
import org.dxc.userservice.shared.application.exceptions.ResourceNotFoundException;
import org.dxc.userservice.user.domain.enums.UserRole;
import org.dxc.userservice.user.domain.valueobjects.Email;
import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.dxc.userservice.user.domain.valueobjects.FirstName;
import org.dxc.userservice.user.domain.valueobjects.LastName;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Keycloak implementation of {@link IIdentityProviderPort}.
 *
 * <p>This is the ONLY class in the entire codebase that knows about Keycloak.
 * If the identity provider changes (Auth0, Okta, custom), only this class
 * and {@link KeycloakAdminConfig} need to be replaced.
 *
 * <p>Package-private visibility on the config is intentional — nothing outside
 * this package should instantiate or reference Keycloak types directly.
 *
 * <h3>Error handling</h3>
 * <p>Keycloak Admin API errors (HTTP 409 Conflict, 404 Not Found) are mapped
 * to application-layer exceptions ({@link DuplicateResourceException},
 * {@link ResourceNotFoundException}) so the handler layer never sees
 * Keycloak-specific types.
 */
@Component
public class KeycloakIdentityProviderAdapter implements IIdentityProviderPort {

    private static final Logger log = LoggerFactory.getLogger(KeycloakIdentityProviderAdapter.class);

    private final Keycloak keycloak;
    private final KeycloakAdminConfig config;

    public KeycloakIdentityProviderAdapter(Keycloak keycloak, KeycloakAdminConfig config) {
        this.keycloak = keycloak;
        this.config = config;
    }

    // ── Create user ───────────────────────────────────────────────────────────

    @Override
    public ExternalAuthId createUser(FirstName firstName, LastName lastName,
                                     Email email, String temporaryPassword) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(email.value());
        user.setEmail(email.value());
        user.setFirstName(firstName.value());
        user.setLastName(lastName.value());
        user.setEnabled(true);
        user.setEmailVerified(false);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(temporaryPassword);
        credential.setTemporary(true); // forces password change on first login
        user.setCredentials(List.of(credential));

        try (Response response = realm().users().create(user)) {
            if (response.getStatus() == 409) {
                throw new DuplicateResourceException(
                        "User with email [" + email.value() + "] already exists in the identity provider.");
            }
            if (response.getStatus() != 201) {
                throw new IllegalStateException(
                        "Identity provider returned unexpected status ["
                                + response.getStatus() + "] when creating user [" + email.value() + "].");
            }

            // Extract the Keycloak subject UUID from the Location header
            String location = response.getHeaderString("Location");
            String keycloakId = location.substring(location.lastIndexOf('/') + 1);

            log.info("User [{}] created in identity provider with subject [{}]",
                    email.value(), keycloakId);

            return ExternalAuthId.of(keycloakId);
        }
    }

    // ── Enable / Disable ─────────────────────────────────────────────────────

    @Override
    public void enableUser(ExternalAuthId externalAuthId) {
        updateEnabled(externalAuthId, true);
        log.info("User [{}] enabled in identity provider", externalAuthId.value());
    }

    @Override
    public void disableUser(ExternalAuthId externalAuthId) {
        updateEnabled(externalAuthId, false);
        log.info("User [{}] disabled in identity provider", externalAuthId.value());
    }

    private void updateEnabled(ExternalAuthId externalAuthId, boolean enabled) {
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(enabled);
        realm().users().get(externalAuthId.value()).update(user);
    }

    // ── Role management ───────────────────────────────────────────────────────

    @Override
    public void assignRole(ExternalAuthId externalAuthId, UserRole role) {
        RoleRepresentation roleRep = findRole(role);
        realm().users()
                .get(externalAuthId.value())
                .roles()
                .realmLevel()
                .add(List.of(roleRep));
        log.info("Role [{}] assigned to user [{}] in identity provider",
                role.name(), externalAuthId.value());
    }

    @Override
    public void revokeRole(ExternalAuthId externalAuthId, UserRole role) {
        RoleRepresentation roleRep = findRole(role);
        realm().users()
                .get(externalAuthId.value())
                .roles()
                .realmLevel()
                .remove(List.of(roleRep));
        log.info("Role [{}] revoked from user [{}] in identity provider",
                role.name(), externalAuthId.value());
    }

    // ── Update profile ────────────────────────────────────────────────────────

    @Override
    public void updateProfile(ExternalAuthId externalAuthId,
                              FirstName firstName, LastName lastName) {
        UserRepresentation user = new UserRepresentation();
        user.setFirstName(firstName.value());
        user.setLastName(lastName.value());
        realm().users().get(externalAuthId.value()).update(user);
        log.info("Profile updated for user [{}] in identity provider", externalAuthId.value());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RealmResource realm() {
        return keycloak.realm(config.getRealm());
    }

    private RoleRepresentation findRole(UserRole role) {
        RoleRepresentation roleRep = realm().roles().get(role.name()).toRepresentation();
        if (roleRep == null) {
            throw new ResourceNotFoundException(
                    "Role [" + role.name() + "] not found in identity provider realm.");
        }
        return roleRep;
    }
}