package org.dxc.userservice.user.features.scheduled;

import java.util.UUID;

/**
 * Projection of a user row eligible for the nightly hard-delete purge —
 * just enough to remove the Keycloak identity and the stored profile picture
 * before purging the row.
 */
public interface IUserPurgeCandidateProjection {

    UUID getId();

    String getExternalAuthId();

    /** Object-storage key of the profile picture, or {@code null} if none. */
    String getProfilePicturePath();
}
