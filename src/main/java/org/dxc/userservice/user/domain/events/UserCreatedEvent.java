package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.seedwork.domain.events.AbstractDomainEvent;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Fired when a new User account is created.
 * Consumed by: Outbox → Kafka → send_account_setup_email consumer (account setup email).
 */
public final class UserCreatedEvent extends AbstractDomainEvent<UUID> {

    private final String externalAuthId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String phone;
    private final LocalDate birthday;

    public UserCreatedEvent(UUID userId, String externalAuthId,
                            String firstName, String lastName,
                            String email, String phone, LocalDate birthday,
                            Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
        this.firstName      = firstName;
        this.lastName       = lastName;
        this.email          = email;
        this.phone          = phone;
        this.birthday       = birthday;
    }

    public String    getExternalAuthId() { return externalAuthId; }
    public String    getFirstName()      { return firstName; }
    public String    getLastName()       { return lastName; }
    public String    getEmail()          { return email; }
    public String    getPhone()          { return phone; }
    public LocalDate getBirthday()       { return birthday; }
}
