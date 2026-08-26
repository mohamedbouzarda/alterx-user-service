package org.dxc.userservice.user.domain.valueobjects;

import org.dxc.userservice.seedwork.domain.exceptions.InvalidValueObjectException;
import org.dxc.userservice.seedwork.domain.valueobjects.ValueObject;

import java.util.UUID;

/**
 * Value Object representing a foreign-key reference to a Team in the org-service.
 * The field is optional at the domain level — a User may not be assigned to a team.
 */
public final class TeamId extends ValueObject {

    private final UUID value;

    private TeamId(UUID value) {
        this.value = value;
    }

    public static TeamId of(UUID value) {
        if (value == null)
            throw new InvalidValueObjectException("TeamId must not be null");
        return new TeamId(value);
    }

    public UUID value() { return value; }

    @Override
    protected Object[] getEqualityComponents() { return new Object[]{value}; }

    @Override
    public String toString() { return value.toString(); }
}
