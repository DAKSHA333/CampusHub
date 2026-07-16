package com.campushub.notes.dto;

/**
 * Download response containing the file URL and current count.
 */
public record NoteDownloadResponse(Long noteId, String fileUrl, long downloadCount) {
}
