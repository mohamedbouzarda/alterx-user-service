package org.dxc.userservice.user.adapter.out.identity;

import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KeycloakIdentityProviderAdapterTest {

    private static final String REALM = "alterx";
    private static final UUID SUBJECT = UUID.randomUUID();

    private final UserResource userResource = mock(UserResource.class);
    private KeycloakIdentityProviderAdapter adapter;

    @BeforeEach
    void setUp() {
        Keycloak keycloak = mock(Keycloak.class);
        RealmResource realm = mock(RealmResource.class);
        UsersResource users = mock(UsersResource.class);
        KeycloakAdminConfig config = mock(KeycloakAdminConfig.class);
        when(config.getRealm()).thenReturn(REALM);
        when(keycloak.realm(REALM)).thenReturn(realm);
        when(realm.users()).thenReturn(users);
        when(users.get(SUBJECT.toString())).thenReturn(userResource);
        adapter = new KeycloakIdentityProviderAdapter(keycloak, config);
    }

    @Test
    @DisplayName("setCampusAttribute sends the full account with campus_id merged into its existing attributes")
    void setCampusAttribute_mergesIntoTheExistingRepresentation() {
        UUID campusId = UUID.randomUUID();
        UserRepresentation existing = new UserRepresentation();
        existing.setUsername("yassin@example.com");
        existing.setEmail("yassin@example.com");
        existing.setFirstName("Yassin");
        existing.setLastName("Saaden");
        existing.setAttributes(Map.of("locale", List.of("fr")));
        when(userResource.toRepresentation()).thenReturn(existing);

        adapter.setCampusAttribute(ExternalAuthId.of(SUBJECT.toString()), campusId);

        ArgumentCaptor<UserRepresentation> sent = ArgumentCaptor.forClass(UserRepresentation.class);
        verify(userResource).update(sent.capture());
        UserRepresentation body = sent.getValue();
        assertThat(body.getUsername()).isEqualTo("yassin@example.com");
        assertThat(body.getFirstName()).isEqualTo("Yassin");
        assertThat(body.getAttributes())
                .containsEntry("campus_id", List.of(campusId.toString()))
                .containsEntry("locale", List.of("fr"));
    }

    @Test
    @DisplayName("setCampusAttribute works for an account that has no attributes yet")
    void setCampusAttribute_handlesAccountWithoutAttributes() {
        UUID campusId = UUID.randomUUID();
        UserRepresentation existing = new UserRepresentation();
        existing.setUsername("new@example.com");
        when(userResource.toRepresentation()).thenReturn(existing);

        adapter.setCampusAttribute(ExternalAuthId.of(SUBJECT.toString()), campusId);

        ArgumentCaptor<UserRepresentation> sent = ArgumentCaptor.forClass(UserRepresentation.class);
        verify(userResource).update(sent.capture());
        assertThat(sent.getValue().getAttributes())
                .containsOnlyKeys("campus_id")
                .containsEntry("campus_id", List.of(campusId.toString()));
    }

    @Test
    @DisplayName("setCampusAttribute does not update when the account cannot be read")
    void setCampusAttribute_doesNotUpdateWhenReadFails() {
        when(userResource.toRepresentation()).thenThrow(new RuntimeException("boom"));

        try {
            adapter.setCampusAttribute(ExternalAuthId.of(SUBJECT.toString()), UUID.randomUUID());
        } catch (RuntimeException expected) {
            // propagated to the caller, which rolls the transaction back
        }

        verify(userResource, never()).update(any());
    }
}
