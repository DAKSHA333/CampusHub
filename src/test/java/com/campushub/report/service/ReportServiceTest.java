package com.campushub.report.service;

import com.campushub.auth.entity.Role;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.report.dto.ReportCreateRequest;
import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.mapper.ReportMapper;
import com.campushub.report.repository.ReportRepository;
import com.campushub.review.repository.ReviewRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private PlacementEntryRepository placementEntryRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(
                reportRepository,
                userRepository,
                reviewRepository,
                placementEntryRepository,
                new ReportMapper(),
                new VerifiedAccountGuard());
    }

    @Test
    void createReportShouldReportReviewUsingAuthenticatedReporter() {
        User reporter = user();
        when(userRepository.findByEmailIgnoreCase("reporter@example.com")).thenReturn(Optional.of(reporter));
        when(reviewRepository.existsById(10L)).thenReturn(true);
        when(reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                eq(reporter.getId()), eq(ReportTargetType.REVIEW), eq(10L), any(Collection.class)))
                .thenReturn(false);
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> savedReport(invocation.getArgument(0)));

        var response = reportService.createReport(
                new ReportCreateRequest(ReportTargetType.REVIEW, 10L, " Spam ", " Harmful details "),
                "reporter@example.com");

        assertThat(response.reportId()).isEqualTo(50L);
        assertThat(response.targetType()).isEqualTo(ReportTargetType.REVIEW);
        assertThat(response.reason()).isEqualTo("Spam");
        assertThat(response.details()).isEqualTo("Harmful details");
        assertThat(response.status()).isEqualTo(ReportStatus.OPEN);

        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getReporterUser()).isSameAs(reporter);
        assertThat(captor.getValue().getStatus()).isEqualTo(ReportStatus.OPEN);
    }

    @Test
    void createReportShouldReportPlacementEntryAndNormalizeBlankDetails() {
        User reporter = user();
        when(userRepository.findByEmailIgnoreCase("reporter@example.com")).thenReturn(Optional.of(reporter));
        when(placementEntryRepository.existsById(20L)).thenReturn(true);
        when(reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                eq(reporter.getId()), eq(ReportTargetType.PLACEMENT_ENTRY), eq(20L), any(Collection.class)))
                .thenReturn(false);
        when(reportRepository.saveAndFlush(any(Report.class))).thenAnswer(invocation -> savedReport(invocation.getArgument(0)));

        var response = reportService.createReport(
                new ReportCreateRequest(ReportTargetType.PLACEMENT_ENTRY, 20L, "Abuse", "   "),
                "reporter@example.com");

        assertThat(response.targetType()).isEqualTo(ReportTargetType.PLACEMENT_ENTRY);
        assertThat(response.details()).isNull();
    }

    @Test
    void createReportShouldRejectUnsupportedTargetMissingTargetAndDuplicate() {
        User reporter = user();
        when(userRepository.findByEmailIgnoreCase("reporter@example.com")).thenReturn(Optional.of(reporter));

        assertThatThrownBy(() -> reportService.createReport(
                new ReportCreateRequest(ReportTargetType.PROFESSOR, 1L, "Bad", null),
                "reporter@example.com"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Target type must be one of REVIEW, PLACEMENT_ENTRY");

        when(reviewRepository.existsById(404L)).thenReturn(false);
        assertThatThrownBy(() -> reportService.createReport(
                new ReportCreateRequest(ReportTargetType.REVIEW, 404L, "Bad", null),
                "reporter@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Report target not found");

        when(reviewRepository.existsById(10L)).thenReturn(true);
        when(reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                eq(reporter.getId()), eq(ReportTargetType.REVIEW), eq(10L), any(Collection.class)))
                .thenReturn(true);
        assertThatThrownBy(() -> reportService.createReport(
                new ReportCreateRequest(ReportTargetType.REVIEW, 10L, "Bad", null),
                "reporter@example.com"))
                .isInstanceOf(ConflictException.class)
                .hasMessage("You have already reported this content");

        verify(reportRepository, never()).saveAndFlush(any(Report.class));
    }

    @Test
    void createReportShouldReturn404WhenAuthenticatedUserMissing() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.createReport(
                new ReportCreateRequest(ReportTargetType.REVIEW, 10L, "Spam", null),
                "missing@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authenticated user not found");
    }

    private Report savedReport(Report report) {
        ReflectionTestUtils.setField(report, "id", 50L);
        ReflectionTestUtils.setField(report, "createdAt", Instant.parse("2026-07-12T00:00:00Z"));
        return report;
    }

    private User user() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);
        user.setFullName("Reporter");
        user.setEmail("reporter@example.com");
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(true);
        return user;
    }
}
