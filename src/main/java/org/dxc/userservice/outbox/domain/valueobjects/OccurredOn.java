package org.dxc.userservice.outbox.domain.valueobjects;

import org.dxc.userservice.outbox.domain.policy.DomainConstraints;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;

import java.time.Instant;
import java.util.Objects;

/**
 * Value object representing when the source domain event occurred.
 */
public final class OccurredOn {
    private final Instant value;

    private OccurredOn(Instant value) {
        this.value = value;
    }

    /**
     * Creates a validated occurrence timestamp.
     *
     * @param occurredOn event occurrence timestamp
     * @return validated occurrence timestamp
     */
    public static OccurredOn of(Instant occurredOn) {
        if (occurredOn == null) throw new InvalidValueObjectException(DomainConstraints.OCCURRED_ON_NOT_NULL_MESSAGE);
        return new OccurredOn(occurredOn);
    }

    /**
     * Returns the occurrence timestamp.
     *
     * @return event occurrence timestamp
     */
    public Instant value() {
        return value;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OccurredOn occurredOn)) return false;
        return Objects.equals(value, occurredOn.value);
    }
    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }
    @Override
    public String toString() {
        return "OccurredOn{" +
                "value=" + value +
                '}';
    }
}
