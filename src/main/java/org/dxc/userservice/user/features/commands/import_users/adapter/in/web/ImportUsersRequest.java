package org.dxc.userservice.user.features.commands.import_users.adapter.in.web;

import org.dxc.userservice.seedwork.application.exceptions.BadRequestException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Web-boundary wrapper for the multipart file uploaded to
 * {@code POST /api/v1/users/import}.
 *
 * <p>Centralises the three file-level guards so the controller stays readable:
 * <ul>
 *   <li><b>Not null</b> — Spring binds {@code @RequestParam} to {@code null}
 *       when the field is absent from the form.</li>
 *   <li><b>Not empty</b> — a zero-byte file passes the null check but carries
 *       no data.</li>
 *   <li><b>Max size</b> — application-level cap (10 MB) independent of Spring's
 *       {@code spring.servlet.multipart.max-file-size}, which throws a
 *       {@code MaxUploadSizeExceededException} before this code is even reached.
 *       Keeping both guards avoids relying solely on container configuration.</li>
 * </ul>
 *
 * <p>Usage in the controller:
 * <pre>{@code
 * new ImportUsersRequest(file).validate();
 * }</pre>
 */
public record ImportUsersRequest(MultipartFile file) {

    /** Application-level size cap: 10 MB. */
    static final long MAX_SIZE_BYTES = 10L * 1024 * 1024;

    /**
     * Validates the wrapped file and throws {@link BadRequestException} on the
     * first violated constraint.
     *
     * @throws BadRequestException if the file is null, empty, or too large
     */
    public void validate() {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(
                    "Import file must not be null or empty.");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new BadRequestException(
                    "Import file exceeds the 10 MB limit (received "
                    + (file.getSize() / (1024 * 1024)) + " MB).");
        }
    }
}
