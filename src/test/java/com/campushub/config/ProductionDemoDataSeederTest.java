package com.campushub.config;

import com.campushub.community.entity.CommunityCommentStatus;
import com.campushub.community.entity.CommunityContentStatus;
import com.campushub.community.entity.CommunityPostType;
import com.campushub.community.repository.AnonymousSessionRepository;
import com.campushub.community.repository.CommunityCommentRepository;
import com.campushub.community.repository.CommunityPollOptionRepository;
import com.campushub.community.repository.CommunityPollVoteRepository;
import com.campushub.community.repository.CommunityPostRepository;
import com.campushub.course.repository.CourseRepository;
import com.campushub.events.repository.EventRepository;
import com.campushub.marketplace.repository.MarketplaceListingRepository;
import com.campushub.notes.repository.NoteRepository;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.professor.repository.ProfessorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:production_demo_seed_enabled;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.cors.allowed-origins=http://localhost:3000",
        "app.jwt.secret=4a9f2b6d8c1e5f7a9b3d6e8f1c2a4b6d8e0f2a4b6d8e1f3a5c7d9e2f4b6a8c1",
        "app.jwt.issuer=CampusHubTest",
        "app.jwt.access-token-ttl=15m",
        "app.jwt.refresh-token-ttl=7d",
        "app.production-demo-seed.enabled=true",
        "app.production-demo-seed.confirm=I_UNDERSTAND"
})
@ActiveProfiles("prod")
class ProductionDemoDataSeederTest {

    @Autowired
    private ProductionDemoDataSeeder seeder;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private PlacementEntryRepository placementEntryRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private MarketplaceListingRepository marketplaceListingRepository;

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private AnonymousSessionRepository anonymousSessionRepository;

    @Autowired
    private CommunityPostRepository communityPostRepository;

    @Autowired
    private CommunityCommentRepository communityCommentRepository;

    @Autowired
    private CommunityPollOptionRepository communityPollOptionRepository;

    @Autowired
    private CommunityPollVoteRepository communityPollVoteRepository;

    @Test
    void productionDemoSeederBeanIsPresentWhenEnabledAndSeedIsIdempotent() {
        assertThat(applicationContext.getBeansOfType(ProductionDemoDataSeeder.class)).hasSize(1);
        awaitSeedCompletion();
        SeedCounts firstRun = counts();

        seeder.seedSynchronouslyForTest();

        assertThat(counts()).isEqualTo(firstRun);
        assertThat(firstRun.professors()).isEqualTo(5);
        assertThat(firstRun.courses()).isEqualTo(5);
        assertThat(firstRun.companies()).isEqualTo(3);
        assertThat(firstRun.placementEntries()).isEqualTo(3);
        assertThat(firstRun.events()).isEqualTo(3);
        assertThat(firstRun.marketplaceListings()).isEqualTo(2);
        assertThat(firstRun.notes()).isEqualTo(2);
        assertThat(firstRun.anonymousSessions()).isEqualTo(3);
        assertThat(firstRun.communityPosts()).isEqualTo(4);
        assertThat(firstRun.pollOptions()).isEqualTo(4);
        assertThat(firstRun.pollVotes()).isEqualTo(3);
        assertThat(firstRun.comments()).isEqualTo(4);
        assertThat(communityPostRepository.findAll().stream()
                .filter(post -> post.getType() == CommunityPostType.POLL)
                .filter(post -> post.getStatus() == CommunityContentStatus.ACTIVE)
                .findFirst())
                .hasValueSatisfying(post -> assertThat(post.getVoteCount()).isEqualTo(3));
    }

    private void awaitSeedCompletion() {
        Instant deadline = Instant.now().plus(Duration.ofSeconds(10));
        while (Instant.now().isBefore(deadline)) {
            if (counts().communityPosts() == 4) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AssertionError("Interrupted while waiting for production demo seed.", ex);
            }
        }
        throw new AssertionError("Production demo seed did not complete within the expected test window.");
    }

    private SeedCounts counts() {
        return new SeedCounts(
                professorRepository.findAll().stream()
                        .filter(professor -> professor.getFullName().startsWith("[DEMO]"))
                        .count(),
                courseRepository.findAll().stream()
                        .filter(course -> course.getTitle().startsWith("[DEMO]"))
                        .count(),
                companyRepository.findAll().stream()
                        .filter(company -> company.getDescription() != null
                                && company.getDescription().contains("Demo company entry"))
                        .count(),
                placementEntryRepository.findAll().stream()
                        .filter(entry -> entry.getTitle().contains("sample experience"))
                        .count(),
                eventRepository.findAll().stream()
                        .filter(event -> event.getTitle().startsWith("[DEMO]"))
                        .count(),
                marketplaceListingRepository.findAll().stream()
                        .filter(listing -> listing.getTitle().startsWith("[DEMO]"))
                        .count(),
                noteRepository.findAll().stream()
                        .filter(note -> note.getTitle().contains("Sample Notes"))
                        .count(),
                anonymousSessionRepository.findAll().stream()
                        .filter(session -> session.getDisplayName().startsWith("Demo Anonymous"))
                        .count(),
                communityPostRepository.findAll().stream()
                        .filter(post -> post.getStatus() == CommunityContentStatus.ACTIVE)
                        .count(),
                communityPollOptionRepository.findAll().size(),
                communityPollVoteRepository.findAll().size(),
                communityCommentRepository.findAll().stream()
                        .filter(comment -> comment.getStatus() == CommunityCommentStatus.ACTIVE)
                        .count()
        );
    }

    private record SeedCounts(
            long professors,
            long courses,
            long companies,
            long placementEntries,
            long events,
            long marketplaceListings,
            long notes,
            long anonymousSessions,
            long communityPosts,
            long pollOptions,
            long pollVotes,
            long comments
    ) {
    }
}
