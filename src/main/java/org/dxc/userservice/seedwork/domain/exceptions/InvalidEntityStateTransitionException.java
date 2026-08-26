package org.dxc.userservice.seedwork.domain.exceptions;

/**
 * Thrown when a state-transition method is called on an entity
 * that is not in the required state.
 *
 * <p>Maps to HTTP 422 Unprocessable Entity.
 *
 * <p>Examples in the User domain:
 * <ul>
 *   <li>Activating a user who is already active</li>
 *   <li>Assigning a role to a deactivated account</li>
 *   <li>Deactivating a user who is already inactive</li>
 * </ul>
 */
public final class InvalidEntityStateTransitionException extends AbstractDomainException {

    public InvalidEntityStateTransitionException(String message) {
        super(message);
    }
}