package com.campushub.report.service;

import com.campushub.audit.AuditLogRepository;
import com.campushub.auth.entity.Role;
import com.campushub.exception.ConflictException;
import com.campushub.report.dto.ModerationAction;
import com.campushub.report.dto.ReportResolutionRequest;
import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.repository.ReportRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ModerationReportConcurrencyTest {

    @Autowired
    private ModerationReportService moderationReportService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void concurrentResolutionShouldAllowOnlyOneSuccess() throws Exception {
        User moderatorOne = seedUser("mod1@example.com", Role.MODERATOR);
        seedUser("mod2@example.com", Role.ADMIN);
        Report report = seedReport(moderatorOne);

        Callable<String> first = () -> resolve(report.getId(), "mod1@example.com");
        Callable<String> second = () -> resolve(report.getId(), "mod2@example.com");

        var executor = Executors.newFixedThreadPool(2);
        try {
            List<String> outcomes = executor.invokeAll(List.of(first, second)).stream()
                    .map(future -> {
                        try {
                            return future.get();
                        } catch (Exception exception) {
                            throw new IllegalStateException(exception);
                        }
                    })
                    .toList();

            assertThat(outcomes).containsExactlyInAnyOrder("success", "conflict");
            assertThat(reportRepository.findById(report.getId()).orElseThrow().getStatus())
                    .isEqualTo(ReportStatus.RESOLVED);
            assertThat(auditLogRepository.countByTargetTypeAndTargetId("REPORT", report.getId()))
                    .isEqualTo(1);
        } finally {
            executor.shutdown();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private String resolve(Long reportId, String email) {
        try {
            moderationReportService.resolveReport(
                    reportId,
                    new ReportResolutionRequest(ModerationAction.RESOLVE_KEEP_CONTENT, "Reviewed"),
                    email);
            return "success";
        } catch (ConflictException exception) {
            return "conflict";
        }
    }

    private Report seedReport(User reporter) {
        Report report = new Report();
        report.setReporterUser(reporter);
        report.setTargetType(ReportTargetType.REVIEW);
        report.setTargetId(999_999L);
        report.setReason("Spam");
        report.setStatus(ReportStatus.OPEN);
        return reportRepository.saveAndFlush(report);
    }

    private User seedUser(String email, Role role) {
        User user = new User();
        user.setFullName("Moderator");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.saveAndFlush(user);
    }
}
