package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.util.regex.Pattern;

/**
 * Value Object representing a validated phone number in E.164 format.
 *
 * <p>E.164 is the international standard for phone numbers:
 * {@code +[country code][subscriber number]} — e.g. {@code +212600123456}.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null and not blank</li>
 *   <li>Does not exceed {@link DomainConstraints#PHONE_MAX_LENGTH} characters</li>
 *   <li>Matches the E.164 pattern: starts with {@code +}, followed by 7–14 digits</li>
 * </ul>
 *
 * <p>Whitespace is stripped before validation. The {@code +} prefix is mandatory —
 * local formats (e.g. {@code 0600123456}) are rejected to enforce consistency
 * across all user records regardless of country.
 */
public final class PhoneNumber extends ValueObject {

    /**
     * E.164 pattern: '+' followed by 7 to 14 digits.
     * Compiled once at class load time.
     */
    private static final Pattern E164_PATTERN =
            Pattern.compile("^\\+[1-9]\\d{6,14}$");

    private final String value;

    private PhoneNumber(String value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code PhoneNumber} from a raw string.
     *
     * @param raw the raw phone input (e.g. "+212 600 123 456" or "+212600123456")
     * @return an immutable, validated {@code PhoneNumber}
     * @throws InvalidValueObjectException if the value is null, blank, too long, or not E.164
     */
    public static PhoneNumber of(String raw) {
        if (raw == null || raw.isBlank())
            throw new InvalidValueObjectException(DomainConstraints.PHONE_BLANK_MESSAGE);

        // Remove internal spaces so "+212 600 123 456" becomes "+212600123456"
        String normalized = raw.strip().replaceAll("\\s", "");

        if (normalized.length() > DomainConstraints.PHONE_MAX_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.PHONE_MAX_LENGTH_EXCEEDED_MESSAGE);

        if (!E164_PATTERN.matcher(normalized).matches())
            throw new InvalidValueObjectException(DomainConstraints.PHONE_INVALID_FORMAT_MESSAGE);

        return new PhoneNumber(normalized);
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