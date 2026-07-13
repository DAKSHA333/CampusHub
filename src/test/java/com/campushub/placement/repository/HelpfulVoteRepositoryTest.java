package com.campushub.placement.repository;

import com.campushub.auth.entity.Role;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.HelpfulVote;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;
import jakarta.persistence.EntityManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:helpful_vote_repository;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class HelpfulVoteRepositoryTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private HelpfulVoteRepository helpfulVoteRepository;

    @Autowired
    private PlacementEntryRepository placementEntryRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void flywayShouldApplyHelpfulVoteSchema() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("2");
    }

    @Test
    void shouldCountAndFindCurrentUserVote() {
        User user = seedUser("student1@example.com");
        User other = seedUser("student2@example.com");
        PlacementEntry entry = seedEntry(user);
        seedVote(user, entry);
        seedVote(other, entry);

        assertThat(helpfulVoteRepository.countByPlacementEntry_Id(entry.getId())).isEqualTo(2);
        assertThat(helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())).isTrue();
        assertThat(helpfulVoteRepository.findByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())).isPresent();
    }

    @Test
    void uniqueConstraintShouldPreventConcurrentDuplicateVotes() {
        User user = seedUser("student3@example.com");
        PlacementEntry entry = seedEntry(user);
        seedVote(user, entry);

        HelpfulVote duplicate = new HelpfulVote();
        duplicate.setUser(user);
        duplicate.setPlacementEntry(entry);

        assertThatThrownBy(() -> helpfulVoteRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletingPlacementEntryShouldCascadeHelpfulVotes() {
        User user = seedUser("student4@example.com");
        PlacementEntry entry = seedEntry(user);
        seedVote(user, entry);
        Long entryId = entry.getId();
        entityManager.flush();
        entityManager.clear();

        PlacementEntry persistedEntry = placementEntryRepository.findById(entryId).orElseThrow();
        placementEntryRepository.delete(persistedEntry);
        placementEntryRepository.flush();

        assertThat(helpfulVoteRepository.countByPlacementEntry_Id(entryId)).isZero();
    }

    private HelpfulVote seedVote(User user, PlacementEntry entry) {
        HelpfulVote vote = new HelpfulVote();
        vote.setUser(user);
        vote.setPlacementEntry(entry);
        return helpfulVoteRepository.saveAndFlush(vote);
    }

    private PlacementEntry seedEntry(User user) {
        Company company = new Company();
        company.setName("OpenAI " + user.getId());
        company.setIndustry("Artificial Intelligence");
        Company savedCompany = companyRepository.saveAndFlush(company);

        PlacementEntry entry = new PlacementEntry();
        entry.setUser(user);
        entry.setCompany(savedCompany);
        entry.setEntryType(PlacementEntryType.OA);
        entry.setRole("SDE");
        entry.setGraduationYear(2026);
        entry.setDifficulty(3);
        entry.setTitle("OA Round");
        entry.setContent("Useful placement experience.");
        entry.setStatus(PlacementEntryStatus.APPROVED);
        return placementEntryRepository.saveAndFlush(entry);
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
