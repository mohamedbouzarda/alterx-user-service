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

/**
 * Keycloak implementation of {@link IIdentityProviderPort}.
 *
 * <p>This is the ONLY class in the codebase that knows about Keycloak.
 * Replacing the IdP means replacing only this class and {@link KeycloakAdminConfig}.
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

    @Override
    public ExternalAuthId createUser(FirstName firstName, LastName lastName, Email email) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(email.value());
        user.setEmail(email.value());
        user.setFirstName(firstName.value());
        user.setLastName(lastName.value());
        user.setEnabled(true);
        user.setEmailVerified(false);
        // No credentials — user sets their own password via the account setup email
        user.setRequiredActions(List.of("VERIFY_EMAIL", "UPDATE_PASSWORD"));

        try (Response response = realm().users().create(user)) {
            if (response.getStatus() == 409)
                throw new DuplicateResourceException(
                        "User with email [" + email.value() + "] already exists in the identity provider.");
            if (response.getStatus() != 201)
                throw new IllegalStateException(
                        "Identity provider returned status [" + response.getStatus() + "].");

            String location = response.getHeaderString("Location");
            String keycloakId = location.substring(location.lastIndexOf('/') + 1);
            log.info("User [{}] created in identity provider with subject [{}]", email.value(), keycloakId);
            return ExternalAuthId.of(keycloakId);
        }
    }

    @Override
    public void sendAccountSetupEmail(ExternalAuthId externalAuthId) {
        realm().users().get(externalAuthId.value())
                .executeActionsEmail(List.of("VERIFY_EMAIL", "UPDATE_PASSWORD"));
        log.info("Account setup email sent to user [{}]", externalAuthId.value());
    }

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

    @Override
    public void assignRole(ExternalAuthId externalAuthId, UserRole role) {
        realm().users().get(externalAuthId.value()).roles().realmLevel().add(List.of(findRole(role)));
        log.info("Role [{}] assigned to user [{}]", role.name(), externalAuthId.value());
    }

    @Override
    public void revokeRole(ExternalAuthId externalAuthId, UserRole role) {
        realm().users().get(externalAuthId.value()).roles().realmLevel().remove(List.of(findRole(role)));
        log.info("Role [{}] revoked from user [{}]", role.name(), externalAuthId.value());
    }

    @Override
    public void updateProfile(ExternalAuthId externalAuthId, FirstName firstName, LastName lastName) {
        UserRepresentation user = new UserRepresentation();
        user.setFirstName(firstName.value());
        user.setLastName(lastName.value());
        realm().users().get(externalAuthId.value()).update(user);
        log.info("Profile updated for user [{}]", externalAuthId.value());
    }

    @Override
    public void resetPassword(ExternalAuthId externalAuthId, String temporaryPassword) {
        realm().users().get(externalAuthId.value())
                .resetPassword(buildCredential(temporaryPassword));
        log.info("Password reset for user [{}]", externalAuthId.value());
    }

    @Override
    public void deleteUser(ExternalAuthId externalAuthId) {
        realm().users().get(externalAuthId.value()).remove();
        log.info("User [{}] deleted from identity provider", externalAuthId.value());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RealmResource realm() {
        return keycloak.realm(config.getRealm());
    }

    private void updateEnabled(ExternalAuthId externalAuthId, boolean enabled) {
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(enabled);
        realm().users().get(externalAuthId.value()).update(user);
    }

    private RoleRepresentation findRole(UserRole role) {
        RoleRepresentation roleRep = realm().roles().get(role.name()).toRepresentation();
        if (roleRep == null)
            throw new ResourceNotFoundException("Role [" + role.name() + "] not found in identity provider.");
        return roleRep;
    }

    private CredentialRepresentation buildCredential(String temporaryPassword) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(temporaryPassword);
        credential.setTemporary(true);
        return credential;
    }
}