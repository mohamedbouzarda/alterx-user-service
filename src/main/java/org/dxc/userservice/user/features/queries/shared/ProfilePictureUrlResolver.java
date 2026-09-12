package org.dxc.userservice.user.features.queries.shared;

import org.dxc.userservice.shared.application.ports.out.IFileStorage;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Turns a stored object-storage key into a short-lived, presigned download URL
 * for read responses. Single source of the TTL policy so every user query
 * exposes profile pictures consistently.
 *
 * <p>MinIO's presigned-URL generation is a local HMAC computation (no network
 * round-trip), so calling this per row in a paginated list is cheap.
 */
@Component
public class ProfilePictureUrlResolver {

    private static final Duration URL_TTL = Duration.ofMinutes(15);

    private final IFileStorage fileStorage;

    public ProfilePictureUrlResolver(IFileStorage fileStorage) {
        this.fileStorage = fileStorage;
    }

    /**
     * @param storagePath the stored object key, or {@code null} if the user has no picture
     * @return a presigned URL valid for a short window, or {@code null}
     */
    public String toUrl(String storagePath) {
        return storagePath == null ? null : fileStorage.getPresignedUrl(storagePath, URL_TTL);
    }
}
