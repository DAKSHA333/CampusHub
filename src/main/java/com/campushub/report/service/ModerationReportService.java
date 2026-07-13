package com.campushub.report.service;

import com.campushub.audit.AuditLog;
import com.campushub.audit.AuditLogRepository;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.report.dto.ModerationAction;
import com.campushub.report.dto.ModerationReportDetailResponse;
import com.campushub.report.dto.ModerationReportSummaryResponse;
import com.campushub.report.dto.ModerationTargetResponse;
import com.campushub.report.dto.ReportResolutionRequest;
import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.mapper.ModerationReportMapper;
import com.campushub.report.repository.ReportRepository;
import com.campushub.review.entity.Review;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.review.repository.ReviewRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

/**
 * Moderator report queue and resolution workflow.
 */
@Service
public class ModerationReportService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private static final Sort QUEUE_SORT = Sort.by(Sort.Order.asc("createdAt"), Sort.Order.asc("id"));

    private final ReportRepository reportRepository;
    private final ReviewRepository reviewRepository;
    private final PlacementEntryRepository placementEntryRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final ModerationReportMapper moderationReportMapper;

    /**
     * Creates the service.
     *
     * @param reportRepository report repository
     * @param reviewRepository review repository
     * @param placementEntryRepository placement entry repository
     * @param userRepository user repository
     * @param auditLogRepository audit log repository
     * @param moderationReportMapper mapper
     */
    public ModerationReportService(
            ReportRepository reportRepository,
            ReviewRepository reviewRepository,
            PlacementEntryRepository placementEntryRepository,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository,
            ModerationReportMapper moderationReportMapper
    ) {
        this.reportRepository = reportRepository;
        this.reviewRepository = reviewRepository;
        this.placementEntryRepository = placementEntryRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.moderationReportMapper = moderationReportMapper;
    }

    /**
     * Finds reports for the moderation queue.
     *
     * @param status optional status filter
     * @param targetType optional target type filter
     * @param createdFrom optional inclusive creation start
     * @param createdTo optional inclusive creation end
     * @param page page index
     * @param size page size
     * @return matching reports
     */
    @Transactional(readOnly = true)
    public Page<ModerationReportSummaryResponse> findReports(
            ReportStatus status,
            ReportTargetType targetType,
            Instant createdFrom,
            Instant createdTo,
            int page,
            int size
    ) {
        validateDateRange(createdFrom, createdTo);
        Specification<Report> specification = Specification.allOf(
                status == null ? null : (root, query, builder) -> builder.equal(root.get("status"), status),
                targetType == null ? null : (root, query, builder) -> builder.equal(root.get("targetType"), targetType),
                createdFrom == null ? null : (root, query, builder) -> builder.greaterThanOrEqualTo(root.get("createdAt"), createdFrom),
                createdTo == null ? null : (root, query, builder) -> builder.lessThanOrEqualTo(root.get("createdAt"), createdTo)
        );

        return reportRepository.findAll(specification, PageRequest.of(page, size, QUEUE_SORT))
                .map(moderationReportMapper::toSummary);
    }

    /**
     * Gets a moderation report detail.
     *
     * @param reportId report identifier
     * @return report detail
     */
    @Transactional(readOnly = true)
    public ModerationReportDetailResponse getReport(Long reportId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
        return moderationReportMapper.toDetail(report, targetSnapshot(report));
    }

    /**
     * Resolves a report and applies the chosen content action.
     *
     * @param reportId report identifier
     * @param request resolution request
     * @param authenticatedEmail acting moderator/admin email
     * @return resolved report detail
     */
    @Transactional
    public ModerationReportDetailResponse resolveReport(
            Long reportId,
            ReportResolutionRequest request,
            String authenticatedEmail
    ) {
        User actor = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        Report report = reportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));

        if (report.getStatus() == ReportStatus.RESOLVED || report.getStatus() == ReportStatus.REJECTED) {
            throw new ConflictException("Report has already been resolved");
        }

        applyContentAction(report, request.action());
        report.setStatus(statusFor(request.action()));
        report.setResolvedByUser(actor);
        report.setResolvedAt(Instant.now());
        report.setResolutionNote(trimOptional(request.moderatorNote()));

        AuditLog auditLog = new AuditLog();
        auditLog.setActorUser(actor);
        auditLog.setAction(request.action().name());
        auditLog.setTargetType("REPORT");
        auditLog.setTargetId(report.getId());
        auditLog.setMetadata(Map.of(
                "reportId", report.getId(),
                "reportedTargetType", report.getTargetType().name(),
                "reportedTargetId", report.getTargetId(),
                "resultingStatus", report.getStatus().name()
        ));
        auditLogRepository.save(auditLog);

        return moderationReportMapper.toDetail(report, targetSnapshot(report));
    }

    private void validateDateRange(Instant createdFrom, Instant createdTo) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new com.campushub.exception.BusinessException("createdFrom must be before or equal to createdTo");
        }
    }

    private void applyContentAction(Report report, ModerationAction action) {
        if (action != ModerationAction.RESOLVE_REMOVE_CONTENT) {
            return;
        }

        switch (report.getTargetType()) {
            case REVIEW -> reviewRepository.findById(report.getTargetId())
                    .ifPresent(review -> review.setStatus(ReviewStatus.HIDDEN));
            case PLACEMENT_ENTRY -> placementEntryRepository.findById(report.getTargetId())
                    .ifPresent(entry -> entry.setStatus(PlacementEntryStatus.HIDDEN));
            default -> {
                // Unsupported targets are not created by the public reporting workflow.
            }
        }
    }

    private ReportStatus statusFor(ModerationAction action) {
        return switch (action) {
            case RESOLVE_KEEP_CONTENT, RESOLVE_REMOVE_CONTENT -> ReportStatus.RESOLVED;
            case REJECT_REPORT -> ReportStatus.REJECTED;
        };
    }

    private ModerationTargetResponse targetSnapshot(Report report) {
        return switch (report.getTargetType()) {
            case REVIEW -> reviewRepository.findById(report.getTargetId())
                    .map(this::reviewTarget)
                    .orElseGet(() -> missingTarget("REVIEW"));
            case PLACEMENT_ENTRY -> placementEntryRepository.findById(report.getTargetId())
                    .map(this::placementTarget)
                    .orElseGet(() -> missingTarget("PLACEMENT_ENTRY"));
            default -> missingTarget(report.getTargetType().name());
        };
    }

    private ModerationTargetResponse reviewTarget(Review review) {
        return new ModerationTargetResponse(
                true,
                "REVIEW",
                review.getTitle(),
                review.getContent(),
                review.getStatus().name(),
                review.getProfessor().getId(),
                review.getCourse().getId(),
                null
        );
    }

    private ModerationTargetResponse placementTarget(PlacementEntry entry) {
        return new ModerationTargetResponse(
                true,
                "PLACEMENT_ENTRY",
                entry.getTitle(),
                entry.getContent(),
                entry.getStatus().name(),
                null,
                null,
                entry.getCompany().getId()
        );
    }

    private ModerationTargetResponse missingTarget(String targetKind) {
        return new ModerationTargetResponse(false, targetKind, null, null, "DELETED", null, null, null);
    }

    private String trimOptional(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
