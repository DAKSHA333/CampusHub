package com.campushub.notes.repository;

import com.campushub.auth.entity.Role;
import com.campushub.course.entity.Course;
import com.campushub.course.repository.CourseRepository;
import com.campushub.notes.entity.Note;
import com.campushub.notes.entity.NoteStatus;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:note_repository_nullable_filters;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class NoteRepositoryTest {

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void searchVisibleShouldAcceptNullSearchAndFileTypeFilters() {
        seedNote();

        var result = noteRepository.searchVisible(
                NoteStatus.ACTIVE,
                null,
                null,
                null,
                PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Note::getTitle)
                .containsExactly("Operating Systems Notes");
    }

    private void seedNote() {
        Course course = new Course();
        course.setCode("CSE901");
        course.setTitle("Operating Systems");
        course.setDepartment("Computer Engineering");
        course.setCredits(4);
        Course savedCourse = courseRepository.saveAndFlush(course);

        User uploader = user("notes-null-filter@example.com");

        Note note = new Note();
        note.setCourse(savedCourse);
        note.setUploader(uploader);
        note.setTitle("Operating Systems Notes");
        note.setDescription("Schedulers and memory management.");
        note.setFileUrl("https://example.com/os.pdf");
        note.setOriginalFileName("os.pdf");
        note.setFileType("PDF");
        note.setFileSizeBytes(1024);
        note.setStatus(NoteStatus.ACTIVE);
        noteRepository.saveAndFlush(note);
    }

    private User user(String email) {
        User user = new User();
        user.setFullName("Repository Tester");
        user.setEmail(email);
        user.setPassword("Password123");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(true);
        return userRepository.saveAndFlush(user);
    }
}
