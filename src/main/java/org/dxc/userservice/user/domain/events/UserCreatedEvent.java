package org.dxc.userservice.user.domain.events;

import org.dxc.userservice.shared.domain.events.AbstractDomainEvent;
import org.dxc.userservice.user.domain.valueobjects.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Fired when a new User account is created.
 * Consumed by: Outbox → Kafka → send_account_setup_email consumer (account setup email).
 *
 * Carries all fields needed by UserCreatedIntegrationEvent so the
 * IntegrationEventMapper can map without accessing the aggregate again.
 * externalAuthId is included so the email consumer can call Keycloak
 * without an extra DB round-trip.
 */
public final class UserCreatedEvent extends AbstractDomainEvent {

    private final ExternalAuthId externalAuthId;
    private final FirstName firstName;
    private final LastName lastName;
    private final Email email;
    private final PhoneNumber phone;
    private final Birthday birthday;

    public UserCreatedEvent(UUID userId, ExternalAuthId externalAuthId,
                            FirstName firstName, LastName lastName,
                            Email email, PhoneNumber phone, Birthday birthday,
                            Instant occurredOn) {
        super(userId, occurredOn);
        this.externalAuthId = externalAuthId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.birthday = birthday;
    }

    public ExternalAuthId getExternalAuthId() { return externalAuthId; }
    public FirstName getFirstName() { return firstName; }
    public LastName getLastName()   { return lastName; }
    public Email getEmail()         { return email; }
    public PhoneNumber getPhone()   { return phone; }
    public Birthday getBirthday()   { return birthday; }
}