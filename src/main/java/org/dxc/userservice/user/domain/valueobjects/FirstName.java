package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

/**
 * Value Object representing a user's first name.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank after stripping</li>
 *   <li>Does not exceed {@link DomainConstraints#FIRST_NAME_MAX_LENGTH} characters</li>
 * </ul>
 *
 * <p>Leading/trailing whitespace is stripped. Internal whitespace is preserved
 * to support names like "JeanClaude" or "Mary Ann".
 */
public final class FirstName extends ValueObject {

    private final String value;

    private FirstName(String value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code FirstName} from a raw string.
     *
     * @param raw the raw first name input
     * @return an immutable, validated {@code FirstName}
     * @throws InvalidValueObjectException if the value is null, blank, or too long
     */
    public static FirstName of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.FIRST_NAME_BLANK_MESSAGE);

        String normalized = raw.strip();

        if (normalized.length() > DomainConstraints.FIRST_NAME_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.FIRST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE);

        return new FirstName(normalized);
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