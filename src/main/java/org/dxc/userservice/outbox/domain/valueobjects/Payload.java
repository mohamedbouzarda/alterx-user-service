package org.dxc.userservice.outbox.domain.valueobjects;

import org.dxc.userservice.outbox.domain.policy.DomainConstraints;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;

import java.util.Objects;

/**
 * Value object containing the serialized event payload stored in the outbox.
 */
public final class Payload {
    private final String value;

    private Payload(String value) {
        this.value = value;
    }

    /**
     * Creates a validated outbox payload.
     *
     * @param payload serialized payload
     * @return validated payload
     */
    public static Payload of(String payload) {
        if (payload == null) throw new InvalidValueObjectException(DomainConstraints.PAYLOAD_NOT_NULL_MESSAGE);
        if (payload.isBlank()) throw new InvalidValueObjectException(DomainConstraints.PAYLOAD_NOT_BLANK_MESSAGE);
        if (payload.length() > DomainConstraints.MAX_PAYLOAD_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.MAX_PAYLOAD_LENGTH_EXCEEDED_MESSAGE);
        return new Payload(payload);
    }

    /**
     * Returns the serialized payload.
     *
     * @return payload
     */
    public String value() {
        return value;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Payload payload)) return false;
        return Objects.equals(value, payload.value);
    }
    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }
    @Override
    public String toString() {
        return "Payload{" +
                "value='" + value + '\'' +
                '}';
    }
}
