package org.dxc.userservice.shared.adapter.in.web.utils;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

public final class MultipartFileUtils {

    private MultipartFileUtils() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    /**
     * Returns the uploaded file's bytes, or throws a 500 if they cannot be read.
     */
    public static byte[] getBytesOrThrow(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to extract bytes from uploaded file.",
                    e
            );
        }
    }
}
