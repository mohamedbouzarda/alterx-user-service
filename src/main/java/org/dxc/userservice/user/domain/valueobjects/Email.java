package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.util.regex.Pattern;

/**
 * Value Object representing a validated, normalized email address.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Does not exceed {@link DomainConstraints#EMAIL_MAX_LENGTH} characters</li>
 *   <li>Matches the RFC 5322 simplified pattern (local@domain.tld)</li>
 * </ul>
 *
 * <p>Stored in lowercase — email addresses are case-insensitive by RFC spec.
 * Normalization happens once here so the rest of the system never deals with
 * mixed-case duplicates.
 */
public final class Email extends ValueObject {

    /**
     * Simplified RFC 5322 pattern. Compiled once at class load — never inside a method.
     * Covers the vast majority of real-world email addresses without being overly strict.
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$");

    private final String value;

    private Email(String value) {
        this.value = value;
    }

    /**
     * Creates a validated, normalized {@code Email} from a raw string.
     *
     * @param raw the raw email input from the client (may have leading/trailing whitespace)
     * @return a normalized, immutable {@code Email}
     * @throws InvalidValueObjectException if the value is null, blank, too long, or malformed
     */
    public static Email of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.EMAIL_BLANK_MESSAGE);

        String normalized = raw.strip().toLowerCase();

        if (normalized.length() > DomainConstraints.EMAIL_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.EMAIL_MAX_LENGTH_EXCEEDED_MESSAGE);

        if (!EMAIL_PATTERN.matcher(normalized).matches())
            throw new InvalidValueObjectException(DomainConstraints.EMAIL_INVALID_FORMAT_MESSAGE);

        return new Email(normalized);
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