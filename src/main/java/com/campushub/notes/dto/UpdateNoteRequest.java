package com.campushub.notes.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

/**
 * Request to update note metadata.
 */
public record UpdateNoteRequest(
        @NotBlank @Size(max = 150) String title,
        @Size(max = 1000) String description,
        @NotNull @Min(1) Long courseId,
        @NotBlank @URL @Size(max = 1000) String fileUrl,
        @NotBlank @Size(max = 255) String originalFileName,
        @NotBlank @Size(max = 150) String fileType,
        @NotNull @Min(1) Long fileSizeBytes
) {
}
