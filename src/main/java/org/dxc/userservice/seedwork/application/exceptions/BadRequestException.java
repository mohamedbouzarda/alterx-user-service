package org.dxc.userservice.seedwork.application.exceptions;

/**
 * Thrown when the caller sends a request that is syntactically or
 * semantically invalid at the application boundary.
 * Maps to HTTP 400 Bad Request via {@code GlobalExceptionHandler}.
 *
 * <p>Typical triggers in the User Service:
 * <ul>
 *   <li>Uploading an import file with an unsupported format</li>
 *   <li>Uploading an empty or null import file</li>
 *   <li>Import file exceeding the configured size or row-count limit</li>
 * </ul>
 */
public class BadRequestException extends AbstractApplicationException {

    public BadRequestException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 400;
    }
}
