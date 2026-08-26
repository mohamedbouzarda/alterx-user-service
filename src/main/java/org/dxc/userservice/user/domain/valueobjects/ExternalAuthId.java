package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.domain.valueobjects.ValueObject;

import java.util.UUID;

/**
 * Value Object representing the subject UUID assigned by the external
 * identity provider (IdP) when a user account is created.
 *
 * <p>The domain deliberately knows nothing about WHICH identity provider
 * is used — Keycloak, Auth0, Okta, Azure AD, etc. are all infrastructure
 * concerns. This Value Object stores the opaque identifier returned by
 * whichever IdP is currently configured behind {@code IIdentityProviderPort}.
 *
 * <p>This means the entire domain and application layer can remain unchanged
 * if the IdP is swapped — only the adapter implementation changes.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Must be a valid UUID string — all major IdPs use UUIDs as subject IDs</li>
 * </ul>
 */
public final class ExternalAuthId extends ValueObject {

    private final String value;

    private ExternalAuthId(String value) {
        this.value = value;
    }

    /**
     * Creates an {@code ExternalAuthId} from the raw subject string
     * returned by the identity provider.
     *
     * @param raw the IdP subject UUID string (e.g. "a1b2c3d4-e5f6-...")
     * @return an immutable {@code ExternalAuthId}
     * @throws InvalidValueObjectException if the value is null, blank, or not a valid UUID
     */
    public static ExternalAuthId of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException("External auth ID must not be blank.");

        String normalized = raw.strip();

        try {
            UUID.fromString(normalized);
        } catch (IllegalArgumentException e) {
            throw new InvalidValueObjectException(
                    "External auth ID must be a valid UUID, got: [" + normalized + "].");
        }

        return new ExternalAuthId(normalized);
    }

    public String value() {
        return value;
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value;
    }
}