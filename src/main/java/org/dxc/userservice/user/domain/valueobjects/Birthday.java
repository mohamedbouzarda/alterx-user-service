package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.shared.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.shared.domain.valueobjects.ValueObject;
import org.dxc.userservice.user.domain.constraint.DomainConstraints;

import java.time.LocalDate;
import java.time.Period;

/**
 * Value Object representing a user's date of birth.
 *
 * <p>Invariants enforced at construction time:
 * <ul>
 *   <li>Not null</li>
 *   <li>Must be in the past (not today, not a future date)</li>
 *   <li>User must be at least {@link DomainConstraints#MINIMUM_AGE_YEARS} years old</li>
 * </ul>
 *
 * <p>Stored as {@link LocalDate} — time zone is irrelevant for a date of birth.
 * The minimum age check uses {@link Period#between(LocalDate, LocalDate)} to
 * handle leap years correctly.
 */
public final class Birthday extends ValueObject {

    private final LocalDate value;

    private Birthday(LocalDate value) {
        this.value = value;
    }

    /**
     * Creates a validated {@code Birthday} from a {@link LocalDate}.
     *
     * @param date the date of birth
     * @return an immutable, validated {@code Birthday}
     * @throws InvalidValueObjectException if date is null, in the future,
     *                                     or violates the minimum age constraint
     */
    public static Birthday of(LocalDate date) {
        if (date == null)
            throw new InvalidValueObjectException(DomainConstraints.BIRTHDAY_NULL_MESSAGE);

        LocalDate today = LocalDate.now();

        if (!date.isBefore(today))
            throw new InvalidValueObjectException(DomainConstraints.BIRTHDAY_FUTURE_MESSAGE);

        int age = Period.between(date, today).getYears();
        if (age < DomainConstraints.MINIMUM_AGE_YEARS)
            throw new InvalidValueObjectException(DomainConstraints.BIRTHDAY_MINIMUM_AGE_MESSAGE);

        return new Birthday(date);
    }

    public LocalDate value() {
        return value;
    }

    /**
     * Returns the user's current age in full years.
     *
     * @return age in years (always &ge; {@link DomainConstraints#MINIMUM_AGE_YEARS})
     */
    public int age() {
        return Period.between(value, LocalDate.now()).getYears();
    }

    @Override
    protected Object[] getEqualityComponents() {
        return new Object[]{value};
    }

    @Override
    public String toString() {
        return value.toString();
    }
}