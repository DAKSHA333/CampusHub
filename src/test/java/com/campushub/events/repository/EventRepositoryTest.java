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
import org.springframework.data.domain.Sort;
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

    private static final OffsetDateTime BASE_TIME = OffsetDateTime.parse("2026-07-20T10:00:00Z");

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void searchShouldAcceptNullFromFilter() {
        seedEvent("Null From Event", BASE_TIME.plusDays(1));

        var result = eventRepository.search(
                null,
                BASE_TIME.plusDays(2),
                null,
                null,
                page());

        assertThat(result.getContent())
                .extracting(Event::getTitle)
                .containsExactly("Null From Event");
    }

    @Test
    void searchShouldAcceptNullToFilter() {
        seedEvent("Null To Event", BASE_TIME.plusDays(2));

        var result = eventRepository.search(
                BASE_TIME.plusDays(1),
                null,
                null,
                null,
                page());

        assertThat(result.getContent())
                .extracting(Event::getTitle)
                .containsExactly("Null To Event");
    }

    @Test
    void searchShouldAcceptNullSearchFilter() {
        seedEvent("Null Search Event", BASE_TIME.plusDays(3));

        var result = eventRepository.search(
                null,
                null,
                null,
                null,
                page());

        assertThat(result.getContent())
                .extracting(Event::getTitle)
                .containsExactly("Null Search Event");
    }

    @Test
    void searchShouldAcceptAllOptionalFiltersNull() {
        seedEvent("All Filters Null Event", BASE_TIME.plusDays(4));

        var result = eventRepository.search(
                null,
                null,
                null,
                null,
                page());

        assertThat(result.getContent())
                .extracting(Event::getTitle)
                .containsExactly("All Filters Null Event");
    }

    @Test
    void searchShouldFilterByNonNullFromAndToRange() {
        seedEvent("Before Window", BASE_TIME.minusDays(1));
        seedEvent("Inside Window", BASE_TIME.plusDays(1));
        seedEvent("After Window", BASE_TIME.plusDays(3));

        var result = eventRepository.search(
                BASE_TIME,
                BASE_TIME.plusDays(2),
                null,
                null,
                page());

        assertThat(result.getContent())
                .extracting(Event::getTitle)
                .containsExactly("Inside Window");
    }

    private void seedEvent(String title, OffsetDateTime startsAt) {
        Event event = new Event();
        event.setOrganizer(user(title.toLowerCase().replace(" ", "-") + "@example.com"));
        event.setTitle(title);
        event.setDescription("Practice interviews and resume reviews.");
        event.setLocation("Seminar Hall");
        event.setStartsAt(startsAt);
        event.setEndsAt(startsAt.plusHours(2));
        event.setCapacity(80);
        event.setStatus(EventStatus.SCHEDULED);
        eventRepository.saveAndFlush(event);
    }

    private PageRequest page() {
        return PageRequest.of(0, 10, Sort.by("startsAt").ascending());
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
