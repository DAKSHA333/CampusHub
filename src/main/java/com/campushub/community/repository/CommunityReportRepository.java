package com.campushub.community.repository;

import com.campushub.community.entity.AnonymousSession;
import com.campushub.community.entity.CommunityReport;
import com.campushub.community.entity.CommunityReportStatus;
import com.campushub.community.entity.CommunityReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CommunityReportRepository extends JpaRepository<CommunityReport, Long> {

    boolean existsByReporterSessionAndTargetTypeAndTargetPublicIdAndStatus(
            AnonymousSession reporterSession,
            CommunityReportTargetType targetType,
            UUID targetPublicId,
            CommunityReportStatus status
    );
}
