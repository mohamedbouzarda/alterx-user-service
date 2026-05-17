package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a new User account is created.
 * Consumed by: Outbox → Kafka → Notification Service (welcome email).
 *
 * Carries all fields needed by UserCreatedIntegrationEvent so the
 * IntegrationEventMapper can map without accessing the aggregate again.
 */
public final class UserCreatedEvent extends AbstractDomainEvent {

    private final FirstName firstName;
    private final LastName lastName;
    private final Email email;
    private final PhoneNumber phone;
    private final Birthday birthday;

    public UserCreatedEvent(UUID userId, FirstName firstName, LastName lastName,
                            Email email, PhoneNumber phone, Birthday birthday,
                            Instant occurredOn) {
        super(userId, occurredOn);
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
    }

    public FirstName getFirstName() { return firstName; }
    public LastName getLastName()   { return lastName; }
    public Email getEmail()         { return email; }
    public PhoneNumber getPhone()   { return phone; }
    public Birthday getBirthday()   { return birthday; }
}