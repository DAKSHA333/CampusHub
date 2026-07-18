package com.campushub.admin.repository;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(AdminAnalyticsRepository.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin_analytics_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class AdminAnalyticsRepositoryTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private AdminAnalyticsRepository adminAnalyticsRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayShouldApplyCurrentAnalyticsSchema() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("5");
    }

    @Test
    void shouldReturnAggregateCountsGroupsAverageAndDailySeries() {
        seedAnalyticsData();

        Instant from = Instant.parse("2026-07-01T00:00:00Z");
        Instant to = Instant.parse("2026-07-13T00:00:00Z");

        assertThat(adminAnalyticsRepository.count("users")).isEqualTo(2);
        assertThat(adminAnalyticsRepository.countCreatedInRange("users", from, to)).isEqualTo(1);
        assertThat(adminAnalyticsRepository.usersByRole())
                .extracting("key", "count")
                .contains(tuple("ADMIN", 1L), tuple("STUDENT", 1L));
        assertThat(adminAnalyticsRepository.usersByStatus())
                .extracting("key", "count")
                .contains(tuple("ACTIVE", 1L), tuple("SUSPENDED", 1L));

        assertThat(adminAnalyticsRepository.count("professors")).isEqualTo(1);
        assertThat(adminAnalyticsRepository.count("courses")).isEqualTo(1);
        assertThat(adminAnalyticsRepository.count("reviews")).isEqualTo(2);
        assertThat(adminAnalyticsRepository.countCreatedInRange("reviews", from, to)).isEqualTo(1);
        assertThat(adminAnalyticsRepository.averageOverallRating()).isEqualByComparingTo(new BigDecimal("4.5000000000"));

        assertThat(adminAnalyticsRepository.count("companies")).isEqualTo(1);
        assertThat(adminAnalyticsRepository.count("placement_entries")).isEqualTo(2);
        assertThat(adminAnalyticsRepository.countCreatedInRange("placement_entries", from, to)).isEqualTo(1);
        assertThat(adminAnalyticsRepository.placementEntriesByType())
                .extracting("key", "count")
                .contains(tuple("INTERVIEW", 1L), tuple("OA", 1L));
        assertThat(adminAnalyticsRepository.count("helpful_votes")).isEqualTo(1);

        assertThat(adminAnalyticsRepository.count("reports")).isEqualTo(3);
        assertThat(adminAnalyticsRepository.countCreatedInRange("reports", from, to)).isEqualTo(2);
        assertThat(adminAnalyticsRepository.pendingReports()).isEqualTo(2);
        assertThat(adminAnalyticsRepository.reportsByStatus())
                .extracting("key", "count")
                .contains(tuple("IN_REVIEW", 1L), tuple("OPEN", 1L), tuple("RESOLVED", 1L));
        assertThat(adminAnalyticsRepository.moderationActionsInRange(from, to)).isEqualTo(1);
        assertThat(adminAnalyticsRepository.reportsCreatedDaily(from, to))
                .extracting("date", "count")
                .contains(tuple(java.time.LocalDate.parse("2026-07-10"), 1L),
                        tuple(java.time.LocalDate.parse("2026-07-11"), 1L));
    }

    private void seedAnalyticsData() {
        jdbcTemplate.update("""
                insert into users (id, uuid, full_name, email, password, role, verified, enabled, created_at, updated_at)
                values
                (1, '11111111-1111-1111-1111-111111111111', 'Student One', 'student@example.com', 'encoded', 'STUDENT', false, true, ?, ?),
                (2, '22222222-2222-2222-2222-222222222222', 'Admin One', 'admin@example.com', 'encoded', 'ADMIN', false, false, ?, ?)
                """,
                ts("2026-07-10T08:00:00Z"), ts("2026-07-10T08:00:00Z"),
                ts("2026-06-01T08:00:00Z"), ts("2026-06-01T08:00:00Z"));
        jdbcTemplate.update("""
                insert into professors (id, full_name, department, created_at, updated_at)
                values (10, 'Dr. Rao', 'Computer Engineering', ?, ?)
                """, ts("2026-07-01T00:00:00Z"), ts("2026-07-01T00:00:00Z"));
        jdbcTemplate.update("""
                insert into courses (id, code, title, department, created_at, updated_at)
                values (20, 'CSE101', 'Data Structures', 'Computer Engineering', ?, ?)
                """, ts("2026-07-01T00:00:00Z"), ts("2026-07-01T00:00:00Z"));
        jdbcTemplate.update("""
                insert into reviews (id, user_id, professor_id, course_id, semester, rating, difficulty, content, created_at, updated_at)
                values
                (30, 1, 10, 20, 'Fall 2026', 5, 3, 'Excellent', ?, ?),
                (31, 2, 10, 20, 'Spring 2026', 4, 4, 'Helpful', ?, ?)
                """,
                ts("2026-07-11T09:00:00Z"), ts("2026-07-11T09:00:00Z"),
                ts("2026-06-11T09:00:00Z"), ts("2026-06-11T09:00:00Z"));
        jdbcTemplate.update("""
                insert into companies (id, name, industry, created_at, updated_at)
                values (40, 'OpenAI', 'Artificial Intelligence', ?, ?)
                """, ts("2026-07-01T00:00:00Z"), ts("2026-07-01T00:00:00Z"));
        jdbcTemplate.update("""
                insert into placement_entries (id, user_id, company_id, entry_type, role, graduation_year, difficulty, title, content, created_at, updated_at)
                values
                (50, 1, 40, 'OA', 'SDE', 2026, 3, 'OA round', 'Details', ?, ?),
                (51, 1, 40, 'INTERVIEW', 'SDE', 2026, 4, 'Interview round', 'Details', ?, ?)
                """,
                ts("2026-07-11T09:00:00Z"), ts("2026-07-11T09:00:00Z"),
                ts("2026-06-11T09:00:00Z"), ts("2026-06-11T09:00:00Z"));
        jdbcTemplate.update("insert into helpful_votes (id, user_id, placement_entry_id, created_at) values (60, 2, 50, ?)",
                ts("2026-07-11T10:00:00Z"));
        jdbcTemplate.update("""
                insert into reports (id, reporter_user_id, target_type, target_id, reason, status, created_at)
                values
                (70, 1, 'REVIEW', 30, 'Spam', 'OPEN', ?),
                (71, 1, 'PLACEMENT_ENTRY', 50, 'Abuse', 'IN_REVIEW', ?)
                """, ts("2026-07-10T00:00:00Z"), ts("2026-07-11T00:00:00Z"));
        jdbcTemplate.update("""
                insert into reports (id, reporter_user_id, target_type, target_id, reason, status, resolved_by_user_id, resolved_at, created_at)
                values (72, 1, 'REVIEW', 31, 'Other', 'RESOLVED', 2, ?, ?)
                """, ts("2026-06-20T00:00:00Z"), ts("2026-06-10T00:00:00Z"));
        jdbcTemplate.update("""
                insert into audit_logs (id, actor_user_id, action, target_type, target_id, created_at)
                values
                (80, 2, 'RESOLVE_KEEP_CONTENT', 'REPORT', 72, ?),
                (81, 2, 'ADMIN_USER_SUSPENDED', 'USER', 1, ?)
                """, ts("2026-07-11T00:00:00Z"), ts("2026-07-11T00:00:00Z"));
    }

    private Timestamp ts(String instant) {
        return Timestamp.from(Instant.parse(instant));
    }

    private org.assertj.core.groups.Tuple tuple(Object... values) {
        return org.assertj.core.groups.Tuple.tuple(values);
    }
}
