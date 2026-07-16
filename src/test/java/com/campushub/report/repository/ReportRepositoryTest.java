package com.campushub.report.repository;

import com.campushub.auth.entity.Role;
import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:report_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class ReportRepositoryTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void flywayShouldApplyReportSchema() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("4");
    }

    @Test
    void shouldDetectActiveDuplicateReportsOnly() {
        User user = seedUser("reporter@example.com");
        seedReport(user, ReportTargetType.REVIEW, 10L, ReportStatus.OPEN);

        assertThat(reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                user.getId(), ReportTargetType.REVIEW, 10L, EnumSet.of(ReportStatus.OPEN, ReportStatus.IN_REVIEW)))
                .isTrue();
        assertThat(reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                user.getId(), ReportTargetType.PLACEMENT_ENTRY, 10L, EnumSet.of(ReportStatus.OPEN, ReportStatus.IN_REVIEW)))
                .isFalse();
    }

    @Test
    void resolvedReportsShouldNotBlockNewActiveReport() {
        User user = seedUser("resolved@example.com");
        seedReport(user, ReportTargetType.REVIEW, 20L, ReportStatus.RESOLVED);

        assertThat(reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                user.getId(), ReportTargetType.REVIEW, 20L, EnumSet.of(ReportStatus.OPEN, ReportStatus.IN_REVIEW)))
                .isFalse();
    }

    private Report seedReport(User user, ReportTargetType targetType, Long targetId, ReportStatus status) {
        Report report = new Report();
        report.setReporterUser(user);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason("Spam");
        report.setDetails("Looks like spam");
        report.setStatus(status);
        if (status == ReportStatus.RESOLVED || status == ReportStatus.REJECTED) {
            ReflectionTestUtils.setField(report, "resolvedAt", Instant.parse("2026-07-12T00:00:00Z"));
        }
        return reportRepository.saveAndFlush(report);
    }

    private User seedUser(String email) {
        User user = new User();
        user.setFullName("Reporter");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        return userRepository.saveAndFlush(user);
    }
}
