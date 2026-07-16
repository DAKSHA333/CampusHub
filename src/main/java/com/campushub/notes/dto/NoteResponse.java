package com.campushub.notes.dto;

import com.campushub.notes.entity.NoteStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Detailed note response.
 */
public record NoteResponse(
        Long id,
        String title,
        String description,
        Long courseId,
        String courseCode,
        String courseTitle,
        String uploaderName,
        String fileUrl,
        String originalFileName,
        String fileType,
        long fileSizeBytes,
        NoteStatus status,
        long downloadCount,
        BigDecimal averageRating,
        long ratingCount,
        Instant createdAt,
        Instant updatedAt
) {
}
