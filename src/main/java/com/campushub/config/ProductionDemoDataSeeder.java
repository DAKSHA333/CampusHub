package com.campushub.config;

import com.campushub.auth.entity.Role;
import com.campushub.community.entity.AnonymousSession;
import com.campushub.community.entity.AnonymousSessionStatus;
import com.campushub.community.entity.CommunityComment;
import com.campushub.community.entity.CommunityCommentStatus;
import com.campushub.community.entity.CommunityContentStatus;
import com.campushub.community.entity.CommunityPollOption;
import com.campushub.community.entity.CommunityPollVote;
import com.campushub.community.entity.CommunityPost;
import com.campushub.community.entity.CommunityPostType;
import com.campushub.community.repository.AnonymousSessionRepository;
import com.campushub.community.repository.CommunityCommentRepository;
import com.campushub.community.repository.CommunityPollOptionRepository;
import com.campushub.community.repository.CommunityPollVoteRepository;
import com.campushub.community.repository.CommunityPostRepository;
import com.campushub.course.entity.Course;
import com.campushub.course.entity.ProfessorCourse;
import com.campushub.course.repository.CourseRepository;
import com.campushub.course.repository.ProfessorCourseRepository;
import com.campushub.events.entity.Event;
import com.campushub.events.entity.EventStatus;
import com.campushub.events.repository.EventRepository;
import com.campushub.marketplace.entity.ContactMethod;
import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import com.campushub.marketplace.entity.MarketplaceListing;
import com.campushub.marketplace.entity.MarketplaceListingStatus;
import com.campushub.marketplace.repository.MarketplaceListingRepository;
import com.campushub.notes.entity.Note;
import com.campushub.notes.entity.NoteStatus;
import com.campushub.notes.repository.NoteRepository;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Explicitly guarded production showcase data loader.
 */
@Component
@Profile("prod")
@ConditionalOnProperty(
        prefix = "app.production-demo-seed",
        name = "enabled",
        havingValue = "true"
)
public class ProductionDemoDataSeeder implements ApplicationListener<ApplicationReadyEvent> {

    public static final String CONFIRMATION_PHRASE = "I_UNDERSTAND";

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductionDemoDataSeeder.class);
    private static final String DEMO_PREFIX = "[DEMO]";
    private static final OffsetDateTime EVENT_BASE_TIME = OffsetDateTime.of(2026, 8, 10, 10, 0, 0, 0, ZoneOffset.UTC);

    private final UserRepository userRepository;
    private final ProfessorRepository professorRepository;
    private final CourseRepository courseRepository;
    private final ProfessorCourseRepository professorCourseRepository;
    private final CompanyRepository companyRepository;
    private final PlacementEntryRepository placementEntryRepository;
    private final EventRepository eventRepository;
    private final MarketplaceListingRepository marketplaceListingRepository;
    private final NoteRepository noteRepository;
    private final AnonymousSessionRepository anonymousSessionRepository;
    private final CommunityPostRepository communityPostRepository;
    private final CommunityCommentRepository communityCommentRepository;
    private final CommunityPollOptionRepository communityPollOptionRepository;
    private final CommunityPollVoteRepository communityPollVoteRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;
    private final boolean enabled;
    private final String confirmation;

    public ProductionDemoDataSeeder(
            UserRepository userRepository,
            ProfessorRepository professorRepository,
            CourseRepository courseRepository,
            ProfessorCourseRepository professorCourseRepository,
            CompanyRepository companyRepository,
            PlacementEntryRepository placementEntryRepository,
            EventRepository eventRepository,
            MarketplaceListingRepository marketplaceListingRepository,
            NoteRepository noteRepository,
            AnonymousSessionRepository anonymousSessionRepository,
            CommunityPostRepository communityPostRepository,
            CommunityCommentRepository communityCommentRepository,
            CommunityPollOptionRepository communityPollOptionRepository,
            CommunityPollVoteRepository communityPollVoteRepository,
            PasswordEncoder passwordEncoder,
            PlatformTransactionManager transactionManager,
            @Value("${app.production-demo-seed.enabled:false}") boolean enabled,
            @Value("${app.production-demo-seed.confirm:}") String confirmation
    ) {
        this.userRepository = userRepository;
        this.professorRepository = professorRepository;
        this.courseRepository = courseRepository;
        this.professorCourseRepository = professorCourseRepository;
        this.companyRepository = companyRepository;
        this.placementEntryRepository = placementEntryRepository;
        this.eventRepository = eventRepository;
        this.marketplaceListingRepository = marketplaceListingRepository;
        this.noteRepository = noteRepository;
        this.anonymousSessionRepository = anonymousSessionRepository;
        this.communityPostRepository = communityPostRepository;
        this.communityCommentRepository = communityCommentRepository;
        this.communityPollOptionRepository = communityPollOptionRepository;
        this.communityPollVoteRepository = communityPollVoteRepository;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.enabled = enabled;
        this.confirmation = confirmation;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (!enabled) {
            LOGGER.info("Production demo seed is disabled.");
            return;
        }
        if (!CONFIRMATION_PHRASE.equals(confirmation)) {
            LOGGER.warn("Production demo seed was requested but confirmation phrase did not match.");
            return;
        }

        Thread seedThread = new Thread(this::seedWithErrorHandling, "production-demo-data-seed");
        seedThread.setDaemon(true);
        seedThread.start();
        LOGGER.info("Production demo seed scheduled after application startup.");
    }

    void seedSynchronouslyForTest() {
        seedWithErrorHandling();
    }

    private void seedWithErrorHandling() {
        try {
            transactionTemplate.executeWithoutResult(status -> seedDemoData());
        } catch (RuntimeException ex) {
            LOGGER.error("Production demo seed failed. Application startup remains unaffected.", ex);
        }
    }

    private void seedDemoData() {
        User demoStudent = user("demo.showcase.student@campushub.local", "Demo Showcase Student", Role.STUDENT, "Third Year");
        User demoPeer = user("demo.showcase.peer@campushub.local", "Demo Showcase Peer", Role.STUDENT, "Final Year");

        Course dataStructures = course("CS101", "Data Structures", "Computer Engineering", 4);
        Course operatingSystems = course("CS204", "Operating Systems", "Computer Engineering", 4);
        Course databaseSystems = course("CS301", "Database Systems", "Computer Engineering", 4);
        Course digitalElectronics = course("EC201", "Digital Electronics", "Electronics and Communication", 3);
        Course engineeringDesign = course("ME210", "Engineering Design", "Mechanical Engineering", 3);

        Professor asha = professor("Dr. Asha Verma", "Computer Engineering", "Professor", "demo.asha.verma@campushub.local");
        Professor rahul = professor("Prof. Rahul Menon", "Computer Engineering", "Associate Professor", "demo.rahul.menon@campushub.local");
        Professor neha = professor("Dr. Neha Kulkarni", "Computer Engineering", "Assistant Professor", "demo.neha.kulkarni@campushub.local");
        Professor arjun = professor("Prof. Arjun Rao", "Electronics and Communication", "Professor", "demo.arjun.rao@campushub.local");
        Professor meera = professor("Dr. Meera Shah", "Mechanical Engineering", "Associate Professor", "demo.meera.shah@campushub.local");

        professorCourse(asha, dataStructures, "Fall 2026");
        professorCourse(rahul, operatingSystems, "Fall 2026");
        professorCourse(neha, databaseSystems, "Fall 2026");
        professorCourse(arjun, digitalElectronics, "Fall 2026");
        professorCourse(meera, engineeringDesign, "Fall 2026");

        Company infosys = company("Infosys", "https://www.infosys.com", "Information Technology");
        Company tcs = company("TCS", "https://www.tcs.com", "Information Technology");
        Company atlassian = company("Atlassian", "https://www.atlassian.com", "Software");

        placementEntry(demoStudent, infosys, PlacementEntryType.OA, "Systems Engineer", 2026, 3,
                "Infosys OA sample experience",
                "Demo placement story: aptitude, pseudocode, and basic SQL practice helped most.");
        placementEntry(demoPeer, tcs, PlacementEntryType.INTERVIEW, "Digital Specialist Engineer", 2026, 4,
                "TCS interview sample experience",
                "Demo placement story: project explanation, Java fundamentals, and DBMS questions.");
        placementEntry(demoStudent, atlassian, PlacementEntryType.EXPERIENCE, "Software Engineer Intern", 2027, 4,
                "Atlassian internship sample experience",
                "Demo placement story: coding round, pair design discussion, and behavioral interview.");

        event(demoStudent, "Campus Coding Sprint", "A demo coding sprint for teams to solve campus-themed problems.",
                "Innovation Lab", EVENT_BASE_TIME, 80);
        event(demoPeer, "Resume Review Workshop", "A demo workshop with peer review and placement preparation tips.",
                "Seminar Hall A", EVENT_BASE_TIME.plusDays(3), 60);
        event(demoStudent, "Open Source Meetup", "A demo meetup for students exploring first open-source contributions.",
                "Library Collaboration Zone", EVENT_BASE_TIME.plusDays(6), 50);

        marketplaceListing(demoStudent, "Used Engineering Mathematics Textbook",
                "Demo listing: clean copy with highlighted formulas and solved examples.",
                MarketplaceCategory.BOOKS, new BigDecimal("350.00"), MarketplaceCondition.GOOD);
        marketplaceListing(demoPeer, "Scientific Calculator",
                "Demo listing: working scientific calculator suitable for lab and exam practice.",
                MarketplaceCategory.ELECTRONICS, new BigDecimal("650.00"), MarketplaceCondition.GOOD);

        note(demoStudent, dataStructures, "CS101 Data Structures Sample Notes",
                "Demo note metadata with a small bundled sample text file.",
                "/demo-notes/cs101-data-structures.txt", "cs101-data-structures.txt");
        note(demoPeer, operatingSystems, "CS204 Operating Systems Sample Notes",
                "Demo note metadata with a small bundled sample text file.",
                "/demo-notes/cs204-operating-systems.txt", "cs204-operating-systems.txt");

        seedCommunity();

        LOGGER.info("Production demo seed completed: professors=5, courses=5, companies=3, placementEntries=3, events=3, marketplaceListings=2, notes=2, communityPosts=4.");
    }

    private User user(String email, String fullName, Role role, String year) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = new User();
            user.setUuid(stableUuid("user:" + email));
            user.setEmail(email);
            user.setFullName(fullName);
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setPhone("+91 9000000000");
            user.setDepartment("Computer Engineering");
            user.setYear(year);
            user.setRole(role);
            user.setVerified(true);
            user.setEnabled(true);
            return userRepository.save(user);
        });
    }

    private Course course(String code, String title, String department, int credits) {
        return courseRepository.findAll().stream()
                .filter(course -> code.equalsIgnoreCase(course.getCode()))
                .findFirst()
                .orElseGet(() -> {
                    Course course = new Course();
                    course.setCode(code);
                    course.setTitle(DEMO_PREFIX + " " + title);
                    course.setDepartment(department);
                    course.setCredits(credits);
                    return courseRepository.save(course);
                });
    }

    private Professor professor(String name, String department, String designation, String email) {
        return professorRepository.findAll().stream()
                .filter(professor -> email.equalsIgnoreCase(professor.getEmail()))
                .findFirst()
                .orElseGet(() -> {
                    Professor professor = new Professor();
                    professor.setFullName(DEMO_PREFIX + " " + name);
                    professor.setDepartment(department);
                    professor.setDesignation(designation);
                    professor.setEmail(email);
                    professor.setBio("Fictional demo professor for CampusHub hackathon walkthroughs.");
                    return professorRepository.save(professor);
                });
    }

    private void professorCourse(Professor professor, Course course, String semester) {
        if (!professorCourseRepository.existsByProfessor_IdAndCourse_Id(professor.getId(), course.getId())) {
            ProfessorCourse professorCourse = new ProfessorCourse();
            professorCourse.setProfessor(professor);
            professorCourse.setCourse(course);
            professorCourse.setSemester(semester);
            professorCourseRepository.save(professorCourse);
        }
    }

    private Company company(String name, String website, String industry) {
        return companyRepository.findAll().stream()
                .filter(company -> name.equalsIgnoreCase(company.getName()))
                .findFirst()
                .orElseGet(() -> {
                    Company company = new Company();
                    company.setName(name);
                    company.setWebsite(website);
                    company.setIndustry(industry);
                    company.setDescription("Demo company entry for CampusHub placement showcase data.");
                    return companyRepository.save(company);
                });
    }

    private PlacementEntry placementEntry(User user, Company company, PlacementEntryType type, String role,
                                          int year, int difficulty, String title, String content) {
        return placementEntryRepository.findAll().stream()
                .filter(entry -> entry.getCompany().getId().equals(company.getId()))
                .filter(entry -> title.equalsIgnoreCase(entry.getTitle()))
                .findFirst()
                .orElseGet(() -> {
                    PlacementEntry entry = new PlacementEntry();
                    entry.setUser(user);
                    entry.setCompany(company);
                    entry.setEntryType(type);
                    entry.setRole(role);
                    entry.setGraduationYear(year);
                    entry.setDifficulty(difficulty);
                    entry.setTitle(title);
                    entry.setContent(content);
                    entry.setStatus(PlacementEntryStatus.APPROVED);
                    return placementEntryRepository.save(entry);
                });
    }

    private Event event(User organizer, String title, String description, String location, OffsetDateTime startsAt, int capacity) {
        String demoTitle = DEMO_PREFIX + " " + title;
        return eventRepository.findAll().stream()
                .filter(event -> demoTitle.equalsIgnoreCase(event.getTitle()))
                .findFirst()
                .orElseGet(() -> {
                    Event event = new Event();
                    event.setOrganizer(organizer);
                    event.setTitle(demoTitle);
                    event.setDescription(description);
                    event.setLocation(location);
                    event.setStartsAt(startsAt);
                    event.setEndsAt(startsAt.plusHours(2));
                    event.setCapacity(capacity);
                    event.setStatus(EventStatus.SCHEDULED);
                    return eventRepository.save(event);
                });
    }

    private MarketplaceListing marketplaceListing(User seller, String title, String description,
                                                  MarketplaceCategory category, BigDecimal price,
                                                  MarketplaceCondition condition) {
        return marketplaceListingRepository.findAll().stream()
                .filter(listing -> (DEMO_PREFIX + " " + title).equalsIgnoreCase(listing.getTitle()))
                .findFirst()
                .orElseGet(() -> {
                    MarketplaceListing listing = new MarketplaceListing();
                    listing.setSeller(seller);
                    listing.setTitle(DEMO_PREFIX + " " + title);
                    listing.setDescription(description);
                    listing.setCategory(category);
                    listing.setPrice(price);
                    listing.setCondition(condition);
                    listing.setLocation("Campus Demo Desk");
                    listing.setContactMethod(ContactMethod.IN_APP);
                    listing.setContactValue("Use CampusHub demo messaging");
                    listing.setStatus(MarketplaceListingStatus.ACTIVE);
                    return marketplaceListingRepository.save(listing);
                });
    }

    private Note note(User uploader, Course course, String title, String description, String fileUrl, String originalFileName) {
        return noteRepository.findAll().stream()
                .filter(note -> title.equalsIgnoreCase(note.getTitle()))
                .findFirst()
                .orElseGet(() -> {
                    Note note = new Note();
                    note.setUploader(uploader);
                    note.setCourse(course);
                    note.setTitle(title);
                    note.setDescription(description);
                    note.setFileUrl(fileUrl);
                    note.setOriginalFileName(originalFileName);
                    note.setFileType("text/plain");
                    note.setFileSizeBytes(256);
                    note.setStatus(NoteStatus.ACTIVE);
                    return noteRepository.save(note);
                });
    }

    private void seedCommunity() {
        AnonymousSession alpha = anonymousSession("Demo Anonymous Alpha");
        AnonymousSession beta = anonymousSession("Demo Anonymous Beta");
        AnonymousSession gamma = anonymousSession("Demo Anonymous Gamma");

        CommunityPost discussion = communityPost(alpha, CommunityPostType.DISCUSSION,
                "Discussion on placement preparation",
                "Demo community post: what preparation routine is helping you balance DSA, projects, and aptitude?");
        CommunityPost question = communityPost(beta, CommunityPostType.QUESTION,
                "Question about operating systems resources",
                "Demo community question: which OS topics should be revised before technical interviews?");
        CommunityPost reminder = communityPost(gamma, CommunityPostType.DISCUSSION,
                "Share your favorite campus productivity habit",
                "Demo community post: small study habits, lab routines, or revision methods that work.");
        CommunityPost poll = communityPost(alpha, CommunityPostType.POLL,
                "Poll: preferred interview language",
                "Demo poll: choose the language you prefer for coding interviews.");

        CommunityComment first = comment(discussion, beta, null, "Demo comment: I split practice between arrays, SQL, and one project story.");
        comment(discussion, gamma, first, "Demo reply: adding a weekly mock interview made that routine easier.");
        comment(question, alpha, null, "Demo comment: process scheduling, memory management, and deadlocks are high value.");
        comment(reminder, beta, null, "Demo comment: a shared checklist before labs keeps the team moving.");

        List<CommunityPollOption> options = List.of(
                pollOption(poll, "Java", 0),
                pollOption(poll, "Python", 1),
                pollOption(poll, "C++", 2),
                pollOption(poll, "JavaScript", 3)
        );
        pollVote(poll, options.get(0), alpha);
        pollVote(poll, options.get(1), beta);
        pollVote(poll, options.get(2), gamma);
        refreshCommunityCounts(List.of(discussion, question, reminder, poll), options);
    }

    private AnonymousSession anonymousSession(String displayName) {
        return anonymousSessionRepository.findAll().stream()
                .filter(session -> displayName.equalsIgnoreCase(session.getDisplayName()))
                .findFirst()
                .orElseGet(() -> {
                    AnonymousSession session = new AnonymousSession();
                    session.setPublicId(stableUuid("session:" + displayName));
                    session.setDisplayName(displayName);
                    session.setAvatarSeed("demo-" + displayName.toLowerCase().replace(" ", "-"));
                    session.setTokenHash(sha256("non-reusable-demo-session:" + displayName));
                    session.setStatus(AnonymousSessionStatus.ACTIVE);
                    session.setExpiresAt(Instant.now().plusSeconds(30L * 24 * 60 * 60));
                    session.setCreatedIpHash(sha256("demo-ip:" + displayName));
                    session.setUserAgentHash(sha256("demo-user-agent"));
                    return anonymousSessionRepository.save(session);
                });
    }

    private CommunityPost communityPost(AnonymousSession session, CommunityPostType type, String title, String body) {
        return communityPostRepository.findAll().stream()
                .filter(post -> title.equalsIgnoreCase(post.getTitle()))
                .findFirst()
                .orElseGet(() -> {
                    CommunityPost post = new CommunityPost();
                    post.setAnonymousSession(session);
                    post.setType(type);
                    post.setTitle(title);
                    post.setBody(body);
                    post.setStatus(CommunityContentStatus.ACTIVE);
                    return communityPostRepository.save(post);
                });
    }

    private CommunityComment comment(CommunityPost post, AnonymousSession session, CommunityComment parent, String body) {
        return communityCommentRepository.findAll().stream()
                .filter(comment -> comment.getPost().getId().equals(post.getId()))
                .filter(comment -> body.equalsIgnoreCase(comment.getBody()))
                .findFirst()
                .orElseGet(() -> {
                    CommunityComment comment = new CommunityComment();
                    comment.setPost(post);
                    comment.setAnonymousSession(session);
                    comment.setParentComment(parent);
                    comment.setBody(body);
                    comment.setStatus(CommunityCommentStatus.ACTIVE);
                    return communityCommentRepository.save(comment);
                });
    }

    private CommunityPollOption pollOption(CommunityPost poll, String text, int displayOrder) {
        return communityPollOptionRepository.findByPostOrderByDisplayOrderAsc(poll).stream()
                .filter(option -> text.equalsIgnoreCase(option.getText()))
                .findFirst()
                .orElseGet(() -> {
                    CommunityPollOption option = new CommunityPollOption();
                    option.setPost(poll);
                    option.setText(text);
                    option.setDisplayOrder(displayOrder);
                    return communityPollOptionRepository.save(option);
                });
    }

    private void pollVote(CommunityPost post, CommunityPollOption option, AnonymousSession session) {
        if (!communityPollVoteRepository.existsByPostAndAnonymousSession(post, session)) {
            CommunityPollVote vote = new CommunityPollVote();
            vote.setPost(post);
            vote.setPollOption(option);
            vote.setAnonymousSession(session);
            communityPollVoteRepository.save(vote);
        }
    }

    private void refreshCommunityCounts(List<CommunityPost> posts, List<CommunityPollOption> options) {
        List<CommunityComment> activeComments = communityCommentRepository.findAll().stream()
                .filter(comment -> comment.getStatus() == CommunityCommentStatus.ACTIVE)
                .toList();
        List<CommunityPollVote> votes = communityPollVoteRepository.findAll();
        for (CommunityPost post : posts) {
            post.setCommentCount((int) activeComments.stream()
                    .filter(comment -> comment.getPost().getId().equals(post.getId()))
                    .count());
            post.setVoteCount((int) votes.stream()
                    .filter(vote -> vote.getPost().getId().equals(post.getId()))
                    .count());
            communityPostRepository.save(post);
        }
        for (CommunityPollOption option : options) {
            option.setVoteCount((int) votes.stream()
                    .filter(vote -> vote.getPollOption().getId().equals(option.getId()))
                    .count());
            communityPollOptionRepository.save(option);
        }
    }

    private UUID stableUuid(String value) {
        return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is required for demo seed hashes.", ex);
        }
    }
}
