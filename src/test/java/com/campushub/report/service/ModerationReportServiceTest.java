package com.campushub.report.service;

import com.campushub.audit.AuditLog;
import com.campushub.audit.AuditLogRepository;
import com.campushub.auth.entity.Role;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.report.dto.ModerationAction;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModerationReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private PlacementEntryRepository placementEntryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    private ModerationReportService moderationReportService;

    @BeforeEach
    void setUp() {
        moderationReportService = new ModerationReportService(
                reportRepository,
                reviewRepository,
                placementEntryRepository,
                userRepository,
                auditLogRepository,
                new ModerationReportMapper());
    }

    @Test
    void findReportsShouldReturnQueueAndRejectInvalidDateRange() {
        Report report = report(ReportTargetType.REVIEW, ReportStatus.OPEN);
        when(reportRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(report)));

        var result = moderationReportService.findReports(
                ReportStatus.OPEN,
                ReportTargetType.REVIEW,
                Instant.parse("2026-07-01T00:00:00Z"),
                Instant.parse("2026-07-12T00:00:00Z"),
                0,
                20);

        assertThat(result.getContent()).extracting("reportId").containsExactly(50L);

        assertThatThrownBy(() -> moderationReportService.findReports(
                null,
                null,
                Instant.parse("2026-07-12T00:00:00Z"),
                Instant.parse("2026-07-01T00:00:00Z"),
                0,
                20))
                .isInstanceOf(BusinessException.class)
                .hasMessage("createdFrom must be before or equal to createdTo");
    }

    @Test
    void getReportShouldReturnReviewAndMissingTargetDetails() {
        Report report = report(ReportTargetType.REVIEW, ReportStatus.OPEN);
        when(reportRepository.findById(50L)).thenReturn(Optional.of(report));
        when(reviewRepository.findById(100L)).thenReturn(Optional.of(review()));

        var detail = moderationReportService.getReport(50L);
        assertThat(detail.target().available()).isTrue();
        assertThat(detail.target().professorId()).isEqualTo(10L);
        assertThat(detail.target().courseId()).isEqualTo(20L);

        when(reportRepository.findById(51L)).thenReturn(Optional.of(report(51L, ReportTargetType.PLACEMENT_ENTRY, ReportStatus.OPEN)));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.empty());
        var missing = moderationReportService.getReport(51L);
        assertThat(missing.target().available()).isFalse();
        assertThat(missing.target().status()).isEqualTo("DELETED");
    }

    @Test
    void resolveKeepAndRejectShouldLeaveTargetsUnchangedAndAudit() {
        User actor = user(1L, "mod@example.com", Role.MODERATOR);
        Review review = review();
        Report keepReport = report(ReportTargetType.REVIEW, ReportStatus.OPEN);
        when(userRepository.findByEmailIgnoreCase("mod@example.com")).thenReturn(Optional.of(actor));
        when(reportRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(keepReport));
        when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));

        var keep = moderationReportService.resolveReport(
                50L,
                new ReportResolutionRequest(ModerationAction.RESOLVE_KEEP_CONTENT, " ok "),
                "mod@example.com");

        assertThat(keep.status()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(review.getStatus()).isEqualTo(ReviewStatus.APPROVED);
        assertThat(keepReport.getResolutionNote()).isEqualTo("ok");

        ArgumentCaptor<AuditLog> audit = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo("RESOLVE_KEEP_CONTENT");
        assertThat(audit.getValue().getTargetType()).isEqualTo("REPORT");
    }

    @Test
    void resolveRemoveShouldHideTargetAndAlreadyResolvedShouldReturn409WithoutAudit() {
        User actor = user(1L, "admin@example.com", Role.ADMIN);
        PlacementEntry entry = placementEntry();
        Report report = report(ReportTargetType.PLACEMENT_ENTRY, ReportStatus.OPEN);
        when(userRepository.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(actor));
        when(reportRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(report));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));

        moderationReportService.resolveReport(
                50L,
                new ReportResolutionRequest(ModerationAction.RESOLVE_REMOVE_CONTENT, null),
                "admin@example.com");

        assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(entry.getStatus()).isEqualTo(PlacementEntryStatus.HIDDEN);

        Report resolved = report(ReportTargetType.REVIEW, ReportStatus.RESOLVED);
        when(reportRepository.findByIdForUpdate(51L)).thenReturn(Optional.of(resolved));
        assertThatThrownBy(() -> moderationReportService.resolveReport(
                51L,
                new ReportResolutionRequest(ModerationAction.REJECT_REPORT, null),
                "admin@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Report has already been resolved");

        verify(auditLogRepository, org.mockito.Mockito.times(1)).save(any(AuditLog.class));
    }

    @Test
    void missingReportShouldReturn404() {
        when(reportRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> moderationReportService.getReport(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Report not found");
    }

    private Report report(ReportTargetType targetType, ReportStatus status) {
        return report(50L, targetType, status);
    }

    private Report report(Long id, ReportTargetType targetType, ReportStatus status) {
        Report report = new Report();
        ReflectionTestUtils.setField(report, "id", id);
        ReflectionTestUtils.setField(report, "createdAt", Instant.parse("2026-07-12T00:00:00Z"));
        report.setReporterUser(user(2L, "reporter@example.com", Role.STUDENT));
        report.setTargetType(targetType);
        report.setTargetId(100L);
        report.setReason("Spam");
        report.setDetails("Details");
        report.setStatus(status);
        return report;
    }

    private Review review() {
        Review review = new Review();
        ReflectionTestUtils.setField(review, "id", 100L);
        var professor = new com.campushub.professor.entity.Professor();
        ReflectionTestUtils.setField(professor, "id", 10L);
        var course = new com.campushub.course.entity.Course();
        ReflectionTestUtils.setField(course, "id", 20L);
        review.setProfessor(professor);
        review.setCourse(course);
        review.setTitle("Review title");
        review.setContent("Review content");
        review.setStatus(ReviewStatus.APPROVED);
        return review;
    }

    private PlacementEntry placementEntry() {
        PlacementEntry entry = new PlacementEntry();
        ReflectionTestUtils.setField(entry, "id", 100L);
        Company company = new Company();
        ReflectionTestUtils.setField(company, "id", 30L);
        entry.setCompany(company);
        entry.setTitle("Entry title");
        entry.setContent("Entry content");
        entry.setStatus(PlacementEntryStatus.APPROVED);
        return entry;
    }

    private User user(Long id, String email, Role role) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setFullName("User");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(role);
        user.setEnabled(true);
        return user;
    }
}
