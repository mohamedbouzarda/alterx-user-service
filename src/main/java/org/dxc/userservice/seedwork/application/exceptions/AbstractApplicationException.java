package org.dxc.userservice.seedwork.application.exceptions;

/**
 * Base class for all application-layer exceptions in the User Service.
 *
 * <p>Every concrete exception must implement {@link #getHttpStatus()} so that
 * the {@code GlobalExceptionHandler} can map it to the correct HTTP response
 * code without any instanceof checks or switch statements.
 *
 * <p>Extends {@link RuntimeException} — callers are never forced to catch
 * application exceptions; they propagate up to the exception handler naturally.
 */
public abstract class AbstractApplicationException extends RuntimeException {

    protected AbstractApplicationException(String message) {
        super(message);
    }

    protected AbstractApplicationException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Returns the HTTP status code this exception maps to.
     * Used by {@code GlobalExceptionHandler} to build the error response.
     *
     * @return an HTTP status code (e.g. 404, 409, 403)
     */
    public abstract int getHttpStatus();
}