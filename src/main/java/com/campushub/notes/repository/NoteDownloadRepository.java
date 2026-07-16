package com.campushub.notes.repository;

import com.campushub.notes.entity.NoteDownload;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for note downloads.
 */
public interface NoteDownloadRepository extends JpaRepository<NoteDownload, Long> {
}
