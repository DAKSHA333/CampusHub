package com.campushub.events.repository;

import com.campushub.auth.entity.Role;
import com.campushub.events.entity.Event;
import com.campushub.events.entity.EventStatus;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:event_repository_nullable_filters;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class EventRepositoryTest {

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void searchShouldAcceptNullSearchFilter() {
        seedEvent();

        var result = eventRepository.search(
                null,
                null,
                null,
                null,
                PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(Event::getTitle)
                .containsExactly("Placement Prep Meetup");
    }

    private void seedEvent() {
        Event event = new Event();
        event.setOrganizer(user("events-null-filter@example.com"));
        event.setTitle("Placement Prep Meetup");
        event.setDescription("Practice interviews and resume reviews.");
        event.setLocation("Seminar Hall");
        event.setStartsAt(OffsetDateTime.now().plusDays(2));
        event.setEndsAt(OffsetDateTime.now().plusDays(2).plusHours(2));
        event.setCapacity(80);
        event.setStatus(EventStatus.SCHEDULED);
        eventRepository.saveAndFlush(event);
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
