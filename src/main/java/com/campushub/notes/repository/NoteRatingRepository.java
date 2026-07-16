package com.campushub.notes.repository;

import com.campushub.notes.entity.NoteRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/**
 * Persistence access for note ratings.
 */
public interface NoteRatingRepository extends JpaRepository<NoteRating, Long> {

    Optional<NoteRating> findByNoteIdAndUserId(Long noteId, Long userId);

    @Query("select coalesce(avg(rating.rating), 0) from NoteRating rating where rating.note.id = :noteId")
    Double averageRating(Long noteId);

    long countByNoteId(Long noteId);
}
