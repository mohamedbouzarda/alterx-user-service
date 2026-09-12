package org.dxc.userservice.shared.application.ports.out;

import java.time.Duration;

/**
 * Output port — contract for object-storage operations.
 *
 * <p>Same storage mechanism as {@code alterx-change-service}'s attachment
 * storage: an S3-compatible backend (MinIO locally, OCI Object Storage in
 * production). See {@code S3CompatibleFileStorage} for the implementation.
 *
 * <p>Unlike change-service's attachments, profile pictures are stored in a
 * private bucket that clients cannot reach directly — {@link #getPresignedUrl}
 * hands out a short-lived, authenticated URL for retrieval instead of exposing
 * the raw storage path.
 */
public interface IFileStorage {

    /**
     * Uploads file content to object storage.
     *
     * @param content  file byte array
     * @param filename original filename
     * @return the storage key (path) the content was stored under
     */
    String upload(byte[] content, String filename);

    /**
     * Deletes the object at the given storage path. Best-effort — failures
     * are logged, not thrown.
     */
    void delete(String storagePath);

    /**
     * Returns a presigned, time-limited URL for retrieving a private object.
     *
     * @param storagePath the storage key returned by {@link #upload}
     * @param expiry      how long the URL remains valid
     * @return a signed URL usable without further authentication until it expires
     */
    String getPresignedUrl(String storagePath, Duration expiry);
}
