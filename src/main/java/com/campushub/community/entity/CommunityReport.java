package com.campushub.community.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "community_reports")
public class CommunityReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_anonymous_session_id", nullable = false)
    private AnonymousSession reporterSession;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 30)
    private CommunityReportTargetType targetType;

    @Column(name = "target_public_id", nullable = false, columnDefinition = "uuid")
    private UUID targetPublicId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CommunityReportReason reason;

    @Column(columnDefinition = "text")
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CommunityReportStatus status = CommunityReportStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (publicId == null) {
            publicId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public AnonymousSession getReporterSession() {
        return reporterSession;
    }

    public void setReporterSession(AnonymousSession reporterSession) {
        this.reporterSession = reporterSession;
    }

    public CommunityReportTargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(CommunityReportTargetType targetType) {
        this.targetType = targetType;
    }

    public UUID getTargetPublicId() {
        return targetPublicId;
    }

    public void setTargetPublicId(UUID targetPublicId) {
        this.targetPublicId = targetPublicId;
    }

    public CommunityReportReason getReason() {
        return reason;
    }

    public void setReason(CommunityReportReason reason) {
        this.reason = reason;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public CommunityReportStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
