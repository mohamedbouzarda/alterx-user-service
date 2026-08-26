package org.dxc.userservice.seedwork.domain.exceptions;

/**
 * Thrown when a Value Object is constructed with an invalid or null value.
 *
 * <p>Maps to HTTP 422 Unprocessable Entity — the request was syntactically
 * valid but semantically rejected by the domain model.
 *
 * <p>Examples: blank email, invalid phone format, future birthday.
 */
public final class InvalidValueObjectException extends AbstractDomainException {

    public InvalidValueObjectException(String message) {
        super(message);
    }
}