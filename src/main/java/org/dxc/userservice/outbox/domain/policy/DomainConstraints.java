package org.dxc.userservice.outbox.domain.policy;

/**
 * Validation limits and messages for the outbox domain model.
 */
public final class DomainConstraints {
    private DomainConstraints() {
        throw new AssertionError("DomainConstraints is a constants namespace and must not be instantiated.");
    }

    // Aggregate ID constraints
    public static final int MAX_AGGREGATE_ID_LENGTH = 40;
    public static final String MAX_AGGREGATE_ID_LENGTH_EXCEEDED_MESSAGE = "Aggregate ID must be at most " + MAX_AGGREGATE_ID_LENGTH + " characters long";
    public static final String AGGREGATE_ID_NOT_NULL_MESSAGE = "Aggregate ID cannot be null";
    public static final String AGGREGATE_ID_NOT_BLANK_MESSAGE = "Aggregate ID cannot be blank";

    // Event type constraints
    public static final int MAX_EVENT_TYPE_LENGTH = 100;
    public static final String MAX_EVENT_TYPE_LENGTH_EXCEEDED_MESSAGE = "Event type must be at most " + MAX_EVENT_TYPE_LENGTH + " characters long";
    public static final String EVENT_TYPE_NOT_NULL_MESSAGE = "Event type cannot be null";
    public static final String EVENT_TYPE_NOT_BLANK_MESSAGE = "Event type cannot be blank";

    // Payload constraints
    public static final int MAX_PAYLOAD_LENGTH = 10000;
    public static final String MAX_PAYLOAD_LENGTH_EXCEEDED_MESSAGE = "Payload must be at most " + MAX_PAYLOAD_LENGTH + " characters long";
    public static final String PAYLOAD_NOT_NULL_MESSAGE = "Payload cannot be null";
    public static final String PAYLOAD_NOT_BLANK_MESSAGE = "Payload cannot be blank";

    // Occurred on constraints
    public static final String OCCURRED_ON_NOT_NULL_MESSAGE = "Occurred on cannot be null";
}

