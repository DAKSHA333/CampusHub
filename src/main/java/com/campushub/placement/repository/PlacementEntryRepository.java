package com.campushub.placement.repository;

import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Persistence access for placement entries.
 */
public interface PlacementEntryRepository extends JpaRepository<PlacementEntry, Long> {

    /**
     * Finds visible placement entries for a company with optional filters.
     *
     * @param companyId company identifier
     * @param entryType optional entry type filter
     * @param role optional role filter
     * @param graduationYear optional graduation year filter
     * @param difficulty optional difficulty filter
     * @param status visible status
     * @param pageable pagination information
     * @return matching placement entries
     */
    @EntityGraph(attributePaths = {"company"})
    @Query("""
            select entry
            from PlacementEntry entry
            where entry.company.id = :companyId
              and entry.status = :status
              and (:entryType is null or entry.entryType = :entryType)
              and (:role is null or lower(entry.role) = lower(:role))
              and (:graduationYear is null or entry.graduationYear = :graduationYear)
              and (:difficulty is null or entry.difficulty = :difficulty)
            """)
    Page<PlacementEntry> findVisibleEntriesByCompany(
            @Param("companyId") Long companyId,
            @Param("entryType") PlacementEntryType entryType,
            @Param("role") String role,
            @Param("graduationYear") Integer graduationYear,
            @Param("difficulty") Integer difficulty,
            @Param("status") PlacementEntryStatus status,
            Pageable pageable
    );

    /**
     * Finds a visible placement entry by id.
     *
     * @param id placement entry identifier
     * @param status visible status
     * @return matching placement entry if present
     */
    @EntityGraph(attributePaths = {"company"})
    Optional<PlacementEntry> findByIdAndStatus(Long id, PlacementEntryStatus status);
}
