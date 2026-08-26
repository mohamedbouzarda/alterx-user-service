package org.dxc.userservice.seedwork.application.exceptions;

/**
 * Thrown when an authenticated user attempts an action they are not
 * authorized to perform on a specific resource.
 * Maps to HTTP 403 Forbidden.
 *
 * <p>This is distinct from 401 Unauthorized (unauthenticated request),
 * which is handled by Spring Security before reaching the application layer.
 * This exception fires AFTER authentication succeeds but a business rule
 * denies the operation — e.g. an Admin trying to modify another Admin's account.
 *
 * <p>Usage:
 * <pre>{@code
 * if (!requesterId.equals(targetUser.getId())) {
 *     throw new ForbiddenAccessException("update", "User");
 * }
 * }</pre>
 */
public class ForbiddenAccessException extends AbstractApplicationException {

    public ForbiddenAccessException(String action, String resource) {
        super(String.format("You are not authorized to perform [%s] on this [%s].", action, resource));
    }

    public ForbiddenAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public int getHttpStatus() {
        return 403;
    }
}