package com.campushub.placement.repository;

import com.campushub.auth.entity.Role;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:placement_entry_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class PlacementEntryRepositoryTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private PlacementEntryRepository placementEntryRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayShouldApplyPlacementEntrySchema() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("5");
    }

    @Test
    void shouldFindApprovedEntriesNewestFirstAndIgnoreHiddenEntries() {
        Company company = seedCompany("OpenAI");
        User user = seedUser("student1@example.com");
        seedEntry(company, user, PlacementEntryType.OA, "SDE", 2026, 3, PlacementEntryStatus.APPROVED,
                Instant.parse("2026-07-11T09:00:00Z"));
        seedEntry(company, user, PlacementEntryType.INTERVIEW, "SDE", 2026, 4, PlacementEntryStatus.APPROVED,
                Instant.parse("2026-07-11T10:00:00Z"));
        seedEntry(company, user, PlacementEntryType.EXPERIENCE, "SDE", 2026, 2, PlacementEntryStatus.HIDDEN,
                Instant.parse("2026-07-11T11:00:00Z"));

        var result = placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(),
                null,
                null,
                null,
                null,
                PlacementEntryStatus.APPROVED,
                newestPage());

        assertThat(result.getContent())
                .extracting(PlacementEntry::getEntryType)
                .containsExactly(PlacementEntryType.INTERVIEW, PlacementEntryType.OA);
    }

    @Test
    void shouldSupportEveryIndividualFilterAndCombinedFilters() {
        Company company = seedCompany("OpenAI");
        User user = seedUser("student2@example.com");
        seedEntry(company, user, PlacementEntryType.OA, "SDE Intern", 2026, 3, PlacementEntryStatus.APPROVED,
                Instant.parse("2026-07-11T09:00:00Z"));
        seedEntry(company, user, PlacementEntryType.INTERVIEW, "Data Analyst", 2025, 4, PlacementEntryStatus.APPROVED,
                Instant.parse("2026-07-11T10:00:00Z"));

        assertThat(placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(), PlacementEntryType.OA, null, null, null, PlacementEntryStatus.APPROVED, newestPage()))
                .extracting(PlacementEntry::getEntryType)
                .containsExactly(PlacementEntryType.OA);

        assertThat(placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(), null, "sde intern", null, null, PlacementEntryStatus.APPROVED, newestPage()))
                .extracting(PlacementEntry::getRole)
                .containsExactly("SDE Intern");

        assertThat(placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(), null, null, 2025, null, PlacementEntryStatus.APPROVED, newestPage()))
                .extracting(PlacementEntry::getGraduationYear)
                .containsExactly(2025);

        assertThat(placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(), null, null, null, 4, PlacementEntryStatus.APPROVED, newestPage()))
                .extracting(PlacementEntry::getDifficulty)
                .containsExactly(4);

        assertThat(placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(), PlacementEntryType.INTERVIEW, "Data Analyst", 2025, 4, PlacementEntryStatus.APPROVED, newestPage()))
                .hasSize(1);
    }

    @Test
    void shouldReturnEmptyResultsAndFindApprovedEntryByIdOnly() {
        Company company = seedCompany("OpenAI");
        User user = seedUser("student3@example.com");
        PlacementEntry hidden = seedEntry(company, user, PlacementEntryType.OA, "SDE", 2026, 3, PlacementEntryStatus.HIDDEN,
                Instant.parse("2026-07-11T09:00:00Z"));

        assertThat(placementEntryRepository.findVisibleEntriesByCompany(
                company.getId(), PlacementEntryType.INTERVIEW, null, null, null, PlacementEntryStatus.APPROVED, newestPage()))
                .isEmpty();
        assertThat(placementEntryRepository.findByIdAndStatus(hidden.getId(), PlacementEntryStatus.APPROVED))
                .isEmpty();
    }

    @Test
    void deletingEntryShouldCascadeHelpfulVotes() {
        Company company = seedCompany("OpenAI");
        User user = seedUser("student4@example.com");
        PlacementEntry entry = seedEntry(company, user, PlacementEntryType.OA, "SDE", 2026, 3, PlacementEntryStatus.APPROVED,
                Instant.parse("2026-07-11T09:00:00Z"));
        jdbcTemplate.update("insert into helpful_votes (user_id, placement_entry_id) values (?, ?)", user.getId(), entry.getId());

        assertThat(helpfulVoteCount(entry.getId())).isEqualTo(1);

        placementEntryRepository.delete(entry);
        placementEntryRepository.flush();

        assertThat(helpfulVoteCount(entry.getId())).isZero();
        assertThat(placementEntryRepository.findById(entry.getId())).isEmpty();
    }

    private Integer helpfulVoteCount(Long entryId) {
        return jdbcTemplate.queryForObject(
                "select count(*) from helpful_votes where placement_entry_id = ?",
                Integer.class,
                entryId);
    }

    private PageRequest newestPage() {
        return PageRequest.of(0, 10, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
    }

    private PlacementEntry seedEntry(
            Company company,
            User user,
            PlacementEntryType type,
            String role,
            Integer graduationYear,
            Integer difficulty,
            PlacementEntryStatus status,
            Instant createdAt
    ) {
        PlacementEntry entry = new PlacementEntry();
        entry.setCompany(company);
        entry.setUser(user);
        entry.setEntryType(type);
        entry.setRole(role);
        entry.setGraduationYear(graduationYear);
        entry.setDifficulty(difficulty);
        entry.setTitle(type + " round");
        entry.setContent("Detailed placement experience.");
        entry.setStatus(status);
        ReflectionTestUtils.setField(entry, "createdAt", createdAt);
        return placementEntryRepository.saveAndFlush(entry);
    }

    private Company seedCompany(String name) {
        Company company = new Company();
        company.setName(name);
        company.setIndustry("Artificial Intelligence");
        return companyRepository.saveAndFlush(company);
    }

    private User seedUser(String email) {
        User user = new User();
        user.setFullName("Test Student");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        return userRepository.saveAndFlush(user);
    }
}
