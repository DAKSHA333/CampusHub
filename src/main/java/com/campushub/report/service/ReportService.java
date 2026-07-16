package com.campushub.report.service;

import com.campushub.exception.BusinessException;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.report.dto.ReportCreateRequest;
import com.campushub.report.dto.ReportResponse;
import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.mapper.ReportMapper;
import com.campushub.report.repository.ReportRepository;
import com.campushub.review.repository.ReviewRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.Set;

/**
 * Workflow for user-submitted content reports.
 */
@Service
public class ReportService {

    private static final Set<ReportStatus> ACTIVE_STATUSES = EnumSet.of(ReportStatus.OPEN, ReportStatus.IN_REVIEW);
    private static final String DUPLICATE_REPORT_MESSAGE = "You have already reported this content";

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final PlacementEntryRepository placementEntryRepository;
    private final ReportMapper reportMapper;
    private final VerifiedAccountGuard verifiedAccountGuard;

    /**
     * Creates the service.
     *
     * @param reportRepository report repository
     * @param userRepository user repository
     * @param reviewRepository review repository
     * @param placementEntryRepository placement entry repository
     * @param reportMapper report mapper
     * @param verifiedAccountGuard verified-account guard
     */
    public ReportService(
            ReportRepository reportRepository,
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            PlacementEntryRepository placementEntryRepository,
            ReportMapper reportMapper,
            VerifiedAccountGuard verifiedAccountGuard
    ) {
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.placementEntryRepository = placementEntryRepository;
        this.reportMapper = reportMapper;
        this.verifiedAccountGuard = verifiedAccountGuard;
    }

    /**
     * Creates a report for the authenticated user.
     *
     * @param request request payload
     * @param authenticatedEmail authenticated principal email
     * @return created report
     */
    @Transactional
    public ReportResponse createReport(ReportCreateRequest request, String authenticatedEmail) {
        User reporter = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        verifiedAccountGuard.requireVerified(reporter);
        validateSupportedTarget(request.targetType());
        validateTargetExists(request.targetType(), request.targetId());

        if (reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                reporter.getId(), request.targetType(), request.targetId(), ACTIVE_STATUSES)) {
            throw new ConflictException(DUPLICATE_REPORT_MESSAGE);
        }

        Report report = new Report();
        report.setReporterUser(reporter);
        report.setTargetType(request.targetType());
        report.setTargetId(request.targetId());
        report.setReason(trimRequired(request.reason()));
        report.setDetails(trimOptional(request.details()));
        report.setStatus(ReportStatus.OPEN);

        return reportMapper.toResponse(reportRepository.saveAndFlush(report));
    }

    private void validateSupportedTarget(ReportTargetType targetType) {
        if (targetType != ReportTargetType.REVIEW && targetType != ReportTargetType.PLACEMENT_ENTRY) {
            throw new BusinessException("Target type must be one of REVIEW, PLACEMENT_ENTRY");
        }
    }

    private void validateTargetExists(ReportTargetType targetType, Long targetId) {
        boolean exists = switch (targetType) {
            case REVIEW -> reviewRepository.existsById(targetId);
            case PLACEMENT_ENTRY -> placementEntryRepository.existsById(targetId);
            default -> false;
        };
        if (!exists) {
            throw new ResourceNotFoundException("Report target not found");
        }
    }

    private String trimRequired(String value) {
        return value.trim();
    }

    private String trimOptional(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
