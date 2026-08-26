package org.dxc.userservice.seedwork.domain.valueobjects;

import java.util.Objects;

/**
 * Base class for all Value Objects in the User bounded context.
 *
 * <p>Value Objects are defined by their value, not their identity.
 * Two Value Objects are equal if and only if all their equality components
 * are equal — no ID comparison, no reference equality.
 *
 * <p>Subclasses must implement {@link #getEqualityComponents()} and return
 * every field that participates in equality. No Lombok, no framework.
 *
 * <h3>Immutability contract</h3>
 * <p>All Value Object fields must be {@code final}. Value Objects must never
 * expose setters. Modification means creating a new instance.
 *
 * <h3>Example</h3>
 * <pre>{@code
 * public final class Email extends ValueObject {
 *     private final String value;
 *
 *     private Email(String value) { this.value = value; }
 *
 *     public static Email of(String raw) {
 *         // validate...
 *         return new Email(normalized);
 *     }
 *
 *     @Override
 *     protected Object[] getEqualityComponents() { return new Object[]{value}; }
 * }
 * }</pre>
 */
public abstract class ValueObject {

    /**
     * Returns the fields that define equality for this Value Object.
     * All returned values participate in {@link #equals(Object)} and {@link #hashCode()}.
     *
     * @return a non-null array of equality components (may contain nulls for optional fields)
     */
    protected abstract Object[] getEqualityComponents();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ValueObject that = (ValueObject) o;
        return Objects.deepEquals(this.getEqualityComponents(), that.getEqualityComponents());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getEqualityComponents());
    }
}