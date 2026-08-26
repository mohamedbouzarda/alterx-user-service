package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

/**
 * Value Object representing a user's last name.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank after stripping</li>
 *   <li>Does not exceed {@link DomainConstraints#LAST_NAME_MAX_LENGTH} characters</li>
 * </ul>
 *
 * <p>Leading/trailing whitespace is stripped. Internal whitespace is preserved
 * to support compound last names like "Ben Ali" or "El Fassi".
 */
public final class LastName extends ValueObject {

    private final String value;

    private LastName(String value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code LastName} from a raw string.
     *
     * @param raw the raw last name input
     * @return an immutable, validated {@code LastName}
     * @throws InvalidValueObjectException if the value is null, blank, or too long
     */
    public static LastName of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.LAST_NAME_BLANK_MESSAGE);

        String normalized = raw.strip();

        if (normalized.length() > DomainConstraints.LAST_NAME_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.LAST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);

        return new LastName(normalized);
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