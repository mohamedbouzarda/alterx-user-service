package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Fired when a User's profile fields are updated.
 * Consumed by: Outbox → Kafka → Audit Service.
 */
public final class UserUpdatedEvent extends AbstractDomainEvent<UUID> {

    private final String    firstName;
    private final String    lastName;
    private final String    email;
    private final String    phone;
    private final LocalDate birthday;

    public UserUpdatedEvent(UUID userId, String firstName, String lastName, String email,
                            String phone, LocalDate birthday, Instant occurredOn) {
        super(userId, occurredOn);
        this.firstName = firstName;
        this.lastName  = lastName;
        this.email     = email;
        this.phone     = phone;
        this.birthday  = birthday;
    }

    public String    getFirstName() { return firstName; }
    public String    getLastName()  { return lastName; }
    public String    getEmail()     { return email; }
    public String    getPhone()     { return phone; }
    public LocalDate getBirthday()  { return birthday; }
}
