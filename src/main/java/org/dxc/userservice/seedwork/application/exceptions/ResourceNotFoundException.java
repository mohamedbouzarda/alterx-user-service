package org.dxc.userservice.seedwork.application.exceptions;

/**
 * Thrown when a requested resource does not exist in the system.
 * Maps to HTTP 404 Not Found.
 *
 * <p>Usage:
 * <pre>{@code
 * userRepository.findById(id)
 *     .orElseThrow(() -> new ResourceNotFoundException("User", id));
 * }</pre>
 */
public class ResourceNotFoundException extends AbstractApplicationException {

    public ResourceNotFoundException(String resourceName, Object resourceId) {
        super(String.format("%s with id=[ %s ] was not found.", resourceName, resourceId.toString()));
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 404;
    }
}