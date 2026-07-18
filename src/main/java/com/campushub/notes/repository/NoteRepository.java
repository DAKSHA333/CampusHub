package com.campushub.notes.repository;

import com.campushub.notes.entity.Note;
import com.campushub.notes.entity.NoteStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Persistence access for notes.
 */
public interface NoteRepository extends JpaRepository<Note, Long> {

    @EntityGraph(attributePaths = {"course", "uploader"})
    @Query("""
            select note
            from Note note
            where note.status = :status
              and (:courseId is null or note.course.id = :courseId)
              and (:fileType is null or lower(note.fileType) = lower(cast(:fileType as string)))
              and (:search is null or lower(note.title) like lower(concat('%', cast(:search as string), '%'))
                    or lower(coalesce(note.description, '')) like lower(concat('%', cast(:search as string), '%')))
            """)
    Page<Note> searchVisible(
            @Param("status") NoteStatus status,
            @Param("courseId") Long courseId,
            @Param("fileType") String fileType,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"course", "uploader"})
    Optional<Note> findByIdAndStatus(Long id, NoteStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select note from Note note where note.id = :id")
    Optional<Note> findByIdForUpdate(@Param("id") Long id);
}
