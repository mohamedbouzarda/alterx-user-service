package org.dxc.userservice.outbox.domain.valueobjects;

import org.dxc.userservice.outbox.domain.policy.DomainConstraints;
import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;

import java.util.Objects;

/**
 * Value object naming the domain event serialized into an outbox event.
 */
public final class EventType {

    private final String value;

    private EventType(String value) {
        this.value = value;
    }

    /**
     * Creates a validated event type.
     *
     * @param value event type name
     * @return validated event type
     */
    public static EventType of(String value) {
        if (value == null) throw new InvalidValueObjectException(DomainConstraints.EVENT_TYPE_NOT_NULL_MESSAGE);
        if (value.isBlank()) throw new InvalidValueObjectException(DomainConstraints.EVENT_TYPE_NOT_BLANK_MESSAGE);
        if (value.length() > DomainConstraints.MAX_EVENT_TYPE_LENGTH)
            throw new InvalidValueObjectException(DomainConstraints.MAX_EVENT_TYPE_LENGTH_EXCEEDED_MESSAGE);
        return new EventType(value);
    }

    /**
     * Returns the event type name.
     *
     * @return event type
     */
    public String value() {
        return value;
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EventType eventType)) return false;
        return Objects.equals(value, eventType.value);
    }
    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
    @Override
    public String toString() {
        return "EventType{" +
                "value='" + value + '\'' +
                '}';
    }
}
