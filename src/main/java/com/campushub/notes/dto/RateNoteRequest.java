package com.campushub.notes.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request to rate a note.
 */
public record RateNoteRequest(@NotNull @Min(1) @Max(5) Integer rating) {
}
