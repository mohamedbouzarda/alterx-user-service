package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a User's profile fields are updated.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class UserUpdatedEvent extends AbstractDomainEvent {

    private final FirstName firstName;
    private final LastName lastName;
    private final PhoneNumber phone;
    private final Birthday birthday;

    public UserUpdatedEvent(UUID userId, FirstName firstName, LastName lastName,
                            PhoneNumber phone, Birthday birthday, Instant occurredOn) {
        super(userId, occurredOn);
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.birthday = birthday;
    }

    public FirstName getFirstName() { return firstName; }
    public LastName getLastName()   { return lastName; }
    public PhoneNumber getPhone()   { return phone; }
    public Birthday getBirthday()   { return birthday; }
}