package com.campushub.report.mapper;

import com.campushub.report.dto.ModerationReportDetailResponse;
import com.campushub.report.dto.ModerationReportSummaryResponse;
import com.campushub.report.dto.ModerationTargetResponse;
import com.campushub.report.entity.Report;
import org.springframework.stereotype.Component;

/**
 * Maps reports into moderator-facing DTOs.
 */
@Component
public class ModerationReportMapper {

    /**
     * Maps a report to a queue summary.
     *
     * @param report source report
     * @return queue summary
     */
    public ModerationReportSummaryResponse toSummary(Report report) {
        return new ModerationReportSummaryResponse(
                report.getId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getStatus(),
                report.getCreatedAt()
        );
    }

    /**
     * Maps a report and target snapshot to detail response.
     *
     * @param report source report
     * @param target target snapshot
     * @return detail response
     */
    public ModerationReportDetailResponse toDetail(Report report, ModerationTargetResponse target) {
        return new ModerationReportDetailResponse(
                report.getId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getDetails(),
                report.getStatus(),
                report.getCreatedAt(),
                report.getResolvedAt(),
                target
        );
    }
}
