package com.campushub.report.repository;

import com.campushub.report.entity.Report;
import com.campushub.report.entity.ReportStatus;
import com.campushub.report.entity.ReportTargetType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

/**
 * Persistence access for user content reports.
 */
public interface ReportRepository extends JpaRepository<Report, Long>, JpaSpecificationExecutor<Report> {

    /**
     * Checks whether the reporter already has an active report for a target.
     *
     * @param reporterUserId reporter user identifier
     * @param targetType target type
     * @param targetId target identifier
     * @param statuses active statuses
     * @return true when an active duplicate exists
     */
    boolean existsByReporterUser_IdAndTargetTypeAndTargetIdAndStatusIn(
            Long reporterUserId,
            ReportTargetType targetType,
            Long targetId,
            Collection<ReportStatus> statuses
    );

    /**
     * Finds reports for queue views with reporter loaded.
     *
     * @param pageable pagination information
     * @return reports page
     */
    @Query("select report from Report report join fetch report.reporterUser")
    Page<Report> findAllWithReporter(Pageable pageable);

    /**
     * Locks a report for moderation resolution.
     *
     * @param id report identifier
     * @return locked report when present
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select report from Report report join fetch report.reporterUser where report.id = :id")
    Optional<Report> findByIdForUpdate(@Param("id") Long id);
}
