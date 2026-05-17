package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;

import java.util.UUID;

/**
 * Value Object representing the Keycloak subject UUID assigned to a user.
 *
 * <p>Set once when the user is created in Keycloak and never changes.
 * It is the stable identifier used by all other services to reference
 * a user (Change Service stores it as {@code changeLeadId}, etc.).
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Must be a valid UUID string (Keycloak always generates UUIDs)</li>
 * </ul>
 */
public final class KeycloakId extends ValueObject {

    private final String value;

    private KeycloakId(String value) {
        this.value = value;
    }

    /**
     * Creates a {@code KeycloakId} from the raw subject string returned by Keycloak.
     *
     * @param raw the Keycloak subject UUID string (e.g. "a1b2c3d4-e5f6-...")
     * @return an immutable {@code KeycloakId}
     * @throws InvalidValueObjectException if the value is null, blank, or not a valid UUID
     */
    public static KeycloakId of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException("Keycloak ID must not be blank.");

        String normalized = raw.strip();

        try {
            UUID.fromString(normalized); // validates UUID format
        } catch (IllegalArgumentException e) {
            throw new InvalidValueObjectException(
                    "Keycloak ID must be a valid UUID, got: [" + normalized + "].");
        }

        return new KeycloakId(normalized);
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