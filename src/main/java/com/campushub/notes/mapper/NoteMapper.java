package com.campushub.notes.mapper;

import com.campushub.notes.dto.NoteResponse;
import com.campushub.notes.entity.Note;
import org.springframework.stereotype.Component;

/**
 * Maps note entities to safe DTOs.
 */
@Component
public class NoteMapper {

    public NoteResponse toResponse(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getDescription(),
                note.getCourse().getId(),
                note.getCourse().getCode(),
                note.getCourse().getTitle(),
                note.getUploader().getFullName(),
                note.getFileUrl(),
                note.getOriginalFileName(),
                note.getFileType(),
                note.getFileSizeBytes(),
                note.getStatus(),
                note.getDownloadCount(),
                note.getAverageRating(),
                note.getRatingCount(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }
}
