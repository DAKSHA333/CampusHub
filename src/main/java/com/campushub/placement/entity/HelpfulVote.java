package com.campushub.placement.entity;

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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * Helpful vote cast by a user for a placement entry.
 */
@Entity
@Table(name = "helpful_votes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_helpful_votes_user_placement_entry",
                columnNames = {"user_id", "placement_entry_id"})
})
public class HelpfulVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "placement_entry_id", nullable = false)
    private PlacementEntry placementEntry;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Required by JPA.
     */
    public HelpfulVote() {
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public PlacementEntry getPlacementEntry() {
        return placementEntry;
    }

    public void setPlacementEntry(PlacementEntry placementEntry) {
        this.placementEntry = placementEntry;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
