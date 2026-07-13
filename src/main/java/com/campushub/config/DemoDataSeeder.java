package com.campushub.config;

import com.campushub.auth.entity.Role;
import com.campushub.course.entity.Course;
import com.campushub.course.entity.ProfessorCourse;
import com.campushub.course.repository.CourseRepository;
import com.campushub.course.repository.ProfessorCourseRepository;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.HelpfulVote;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.HelpfulVoteRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.professor.entity.Professor;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import com.campushub.report.repository.ReportRepository;
import com.campushub.review.entity.Review;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.review.repository.ReviewRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Idempotent fictional data loader for local demos only.
 */
@Component
@Profile("demo & !prod")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final ProfessorRepository professorRepository;
    private final CourseRepository courseRepository;
    private final ProfessorCourseRepository professorCourseRepository;
    private final ReviewRepository reviewRepository;
    private final CompanyRepository companyRepository;
    private final PlacementEntryRepository placementEntryRepository;
    private final HelpfulVoteRepository helpfulVoteRepository;
    private final ReportRepository reportRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;
    private final String demoPassword;

    public DemoDataSeeder(
            UserRepository userRepository,
            ProfessorRepository professorRepository,
            CourseRepository courseRepository,
            ProfessorCourseRepository professorCourseRepository,
            ReviewRepository reviewRepository,
            CompanyRepository companyRepository,
            PlacementEntryRepository placementEntryRepository,
            HelpfulVoteRepository helpfulVoteRepository,
            ReportRepository reportRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.seed.enabled:false}") boolean seedEnabled,
            @Value("${app.demo.seed.password:CampusHubDemo123!}") String demoPassword
    ) {
        this.userRepository = userRepository;
        this.professorRepository = professorRepository;
        this.courseRepository = courseRepository;
        this.professorCourseRepository = professorCourseRepository;
        this.reviewRepository = reviewRepository;
        this.companyRepository = companyRepository;
        this.placementEntryRepository = placementEntryRepository;
        this.helpfulVoteRepository = helpfulVoteRepository;
        this.reportRepository = reportRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            LOGGER.info("Demo data seeding is disabled.");
            return;
        }

        User student = user("demo.student@campushub.local", "Demo Student", Role.STUDENT, "Second Year");
        User peer = user("demo.peer@campushub.local", "Demo Peer", Role.STUDENT, "Third Year");
        User moderator = user("demo.moderator@campushub.local", "Demo Moderator", Role.MODERATOR, null);
        User admin = user("demo.admin@campushub.local", "Demo Admin", Role.ADMIN, null);

        Course ds = course("CSE201", "Data Structures", "Computer Engineering", 4);
        Course dbms = course("CSE305", "Database Management Systems", "Computer Engineering", 4);
        Course ai = course("CSE407", "Applied Artificial Intelligence", "Computer Engineering", 3);

        Professor rao = professor("Dr. Asha Rao", "Computer Engineering", "Professor", "asha.rao@campushub.local");
        Professor mehta = professor("Prof. Nikhil Mehta", "Computer Engineering", "Associate Professor", "nikhil.mehta@campushub.local");

        professorCourse(rao, ds, "Fall 2026");
        professorCourse(rao, dbms, "Fall 2026");
        professorCourse(mehta, ai, "Spring 2027");

        Review raoReview = review(student, rao, ds, "Fall 2026", 5, 3, "Clear and practical", "Explains core concepts with useful lab examples.", false);
        review(peer, rao, dbms, "Fall 2026", 4, 4, "Demanding but fair", "Assignments are challenging, but feedback is specific.", true);
        review(student, mehta, ai, "Spring 2027", 4, 2, "Great AI overview", "Good balance of theory, projects, and interview discussion.", false);

        Company acme = company("Acme Cloud Labs", "https://example.com/acme-cloud", "Cloud Infrastructure");
        Company orbit = company("Orbit Fintech", "https://example.com/orbit-fintech", "Financial Technology");

        PlacementEntry oa = placementEntry(student, acme, PlacementEntryType.OA, "Backend Intern", 2027, 3,
                "OA focused on APIs and SQL", "Two coding questions, one SQL query, and a short API design prompt.");
        PlacementEntry interview = placementEntry(peer, acme, PlacementEntryType.INTERVIEW, "Software Engineer", 2026, 4,
                "Three interview rounds", "DSA, system design basics, and a behavioral round with project discussion.");
        placementEntry(student, orbit, PlacementEntryType.EXPERIENCE, "Data Analyst Intern", 2027, 2,
                "Friendly analytics interview", "Case-study style discussion around dashboards and metrics.");

        helpfulVote(peer, oa);
        helpfulVote(student, interview);
        oa.setHelpfulCount((int) helpfulVoteRepository.countByPlacementEntry_Id(oa.getId()));
        interview.setHelpfulCount((int) helpfulVoteRepository.countByPlacementEntry_Id(interview.getId()));

        report(student, ReportTargetType.PLACEMENT_ENTRY, interview.getId(), "Needs review",
                "Demo pending report for moderator workflow.", ReportStatus.OPEN, null);
        report(peer, ReportTargetType.REVIEW, raoReview.getId(), "Incorrect content",
                "Demo resolved report for analytics and history.", ReportStatus.RESOLVED, moderator);

        LOGGER.info("Demo data ready. Accounts: demo.student@campushub.local, demo.moderator@campushub.local, demo.admin@campushub.local");
    }

    private User user(String email, String fullName, Role role, String year) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = new User();
            user.setUuid(UUID.nameUUIDFromBytes(email.getBytes()));
            user.setEmail(email);
            user.setFullName(fullName);
            user.setPassword(passwordEncoder.encode(demoPassword));
            user.setPhone("+91 9000000000");
            user.setDepartment("Computer Engineering");
            user.setYear(year);
            user.setRole(role);
            user.setVerified(true);
            user.setEnabled(true);
            return userRepository.save(user);
        });
    }

    private Professor professor(String name, String department, String designation, String email) {
        return professorRepository.findAll().stream()
                .filter(professor -> email.equalsIgnoreCase(professor.getEmail()))
                .findFirst()
                .orElseGet(() -> {
                    Professor professor = new Professor();
                    professor.setFullName(name);
                    professor.setDepartment(department);
                    professor.setDesignation(designation);
                    professor.setEmail(email);
                    professor.setBio("Fictional demo professor for CampusHub V1 walkthroughs.");
                    return professorRepository.save(professor);
                });
    }

    private Course course(String code, String title, String department, int credits) {
        return courseRepository.findAll().stream()
                .filter(course -> code.equalsIgnoreCase(course.getCode()))
                .findFirst()
                .orElseGet(() -> {
                    Course course = new Course();
                    course.setCode(code);
                    course.setTitle(title);
                    course.setDepartment(department);
                    course.setCredits(credits);
                    return courseRepository.save(course);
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

    private Review review(User user, Professor professor, Course course, String semester, int rating, int difficulty,
                          String title, String content, boolean anonymous) {
        Optional<Review> existing = reviewRepository.findAll().stream()
                .filter(review -> review.getUser().getId().equals(user.getId()))
                .filter(review -> review.getProfessor().getId().equals(professor.getId()))
                .filter(review -> review.getCourse().getId().equals(course.getId()))
                .filter(review -> review.getSemester().equalsIgnoreCase(semester))
                .findFirst();
        return existing.orElseGet(() -> {
            Review review = new Review();
            review.setUser(user);
            review.setProfessor(professor);
            review.setCourse(course);
            review.setSemester(semester);
            review.setRating(rating);
            review.setDifficulty(difficulty);
            review.setTitle(title);
            review.setContent(content);
            review.setAnonymous(anonymous);
            review.setStatus(ReviewStatus.APPROVED);
            return reviewRepository.save(review);
        });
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
                    company.setDescription("Fictional company used for CampusHub placement demos.");
                    return companyRepository.save(company);
                });
    }

    private PlacementEntry placementEntry(User user, Company company, PlacementEntryType type, String role,
                                          int year, int difficulty, String title, String content) {
        return placementEntryRepository.findAll().stream()
                .filter(entry -> entry.getUser().getId().equals(user.getId()))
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

    private void helpfulVote(User user, PlacementEntry entry) {
        if (!helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())) {
            HelpfulVote vote = new HelpfulVote();
            vote.setUser(user);
            vote.setPlacementEntry(entry);
            helpfulVoteRepository.save(vote);
        }
    }

    private void report(User reporter, ReportTargetType targetType, Long targetId, String reason, String details,
                        ReportStatus status, User resolvedBy) {
        List<ReportStatus> activeStatuses = List.of(ReportStatus.OPEN, ReportStatus.IN_REVIEW);
        boolean existingAnyStatus = reportRepository.findAll().stream()
                .anyMatch(report -> report.getReporterUser().getId().equals(reporter.getId())
                        && report.getTargetType() == targetType
                        && report.getTargetId().equals(targetId)
                        && report.getReason().equalsIgnoreCase(reason));
        if (existingAnyStatus) {
            return;
        }
        if (reportRepository.existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
                reporter.getId(), targetType, targetId, activeStatuses)) {
            return;
        }
        Report report = new Report();
        report.setReporterUser(reporter);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(reason);
        report.setDetails(details);
        report.setStatus(status);
        if (status == ReportStatus.RESOLVED || status == ReportStatus.REJECTED) {
            report.setResolvedByUser(resolvedBy);
            report.setResolvedAt(Instant.now());
            report.setResolutionNote("Demo moderation outcome.");
        }
        reportRepository.save(report);
    }
}
