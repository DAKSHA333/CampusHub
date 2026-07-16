package com.campushub.notes.entity;

import com.campushub.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Auditable note download event.
 */
@Entity
@Table(name = "note_downloads")
public class NoteDownload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "note_id", nullable = false)
    private Note note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "downloaded_at", nullable = false, updatable = false)
    private Instant downloadedAt;

    public NoteDownload() {
    }

    @PrePersist
    void onCreate() {
        if (downloadedAt == null) {
            downloadedAt = Instant.now();
        }
    }

    public void setNote(Note note) {
        this.note = note;
    }

    public void setUser(User user) {
        this.user = user;
    }
}
