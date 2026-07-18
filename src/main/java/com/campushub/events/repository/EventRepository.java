package com.campushub.events.repository;

import com.campushub.events.entity.Event;
import com.campushub.events.entity.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Persistence access for events.
 */
public interface EventRepository extends JpaRepository<Event, Long> {

    @EntityGraph(attributePaths = {"organizer"})
    @Query("""
            select event
            from Event event
            where (:status is null and event.status <> com.campushub.events.entity.EventStatus.CANCELLED
                   or :status is not null and event.status = :status)
              and (cast(:from as java.time.OffsetDateTime) is null or event.startsAt >= :from)
              and (cast(:to as java.time.OffsetDateTime) is null or event.startsAt <= :to)
              and (:search is null or lower(event.title) like lower(concat('%', cast(:search as string), '%'))
                    or lower(coalesce(event.description, '')) like lower(concat('%', cast(:search as string), '%')))
            """)
    Page<Event> search(
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to,
            @Param("status") EventStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"organizer"})
    Optional<Event> findWithOrganizerById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from Event event where event.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);

    Page<Event> findByOrganizerId(Long organizerId, Pageable pageable);
}
