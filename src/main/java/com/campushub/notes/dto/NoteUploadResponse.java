package com.campushub.notes.dto;

/**
 * Safe metadata returned after a note file upload is validated and stored.
 */
public record NoteUploadResponse(
        String fileUrl,
        String storageKey,
        String originalFileName,
        String fileType,
        long fileSizeBytes
) {
}
