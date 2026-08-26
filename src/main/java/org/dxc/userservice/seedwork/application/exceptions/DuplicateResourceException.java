package org.dxc.userservice.seedwork.application.exceptions;

/**
 * Thrown when attempting to create a resource that already exists.
 * Maps to HTTP 409 Conflict.
 *
 * <p>Typical triggers in the User Service:
 * <ul>
 *   <li>Creating a user with an email address already registered</li>
 *   <li>Assigning a Keycloak role that is already active for this user</li>
 * </ul>
 *
 * <p>Usage:
 * <pre>{@code
 * if (userRepository.existsByEmail(email)) {
 *     throw new DuplicateResourceException("User", email);
 * }
 * }</pre>
 */
public class DuplicateResourceException extends AbstractApplicationException {

    public DuplicateResourceException(String resourceName, Object info) {
        super(String.format("%s with info=[ %s ] already exists.", resourceName, info));
    }

    public DuplicateResourceException(String message) {
        super(message);
    }

    @Override
    public int getHttpStatus() {
        return 409;
    }
}