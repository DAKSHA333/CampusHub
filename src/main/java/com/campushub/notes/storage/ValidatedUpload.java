package com.campushub.notes.storage;

/**
 * A file that has passed content, size, MIME, and filename validation.
 */
public record ValidatedUpload(
        byte[] content,
        String storageFileName,
        String originalFileName,
        String contentType,
        long sizeBytes
) {
}
