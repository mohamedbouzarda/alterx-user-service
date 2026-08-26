package org.dxc.userservice.seedwork.domain.exceptions;

/**
 * Base class for all domain-layer exceptions in the User bounded context.
 *
 * <p>Domain exceptions represent violated business invariants — they are thrown
 * inside Aggregate Roots and Value Objects when business rules are broken.
 * They are framework-free and carry no HTTP status: the application layer
 * catches them and re-throws as {@code AbstractApplicationException} if needed,
 * or the {@code GlobalExceptionHandler} maps them directly to 422.
 *
 * <p>Examples: trying to activate an already-active user, assigning a role
 * to a deactivated account, providing an invalid email format.
 */
public abstract class AbstractDomainException extends RuntimeException {

    protected AbstractDomainException(String message) {
        super(message);
    }

    protected AbstractDomainException(String message, Throwable cause) {
        super(message, cause);
    }
}