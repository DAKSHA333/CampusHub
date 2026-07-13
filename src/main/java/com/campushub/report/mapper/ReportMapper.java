package com.campushub.report.mapper;

import com.campushub.report.dto.ReportResponse;
import com.campushub.report.entity.Report;
import org.springframework.stereotype.Component;

/**
 * Maps reports into safe API responses.
 */
@Component
public class ReportMapper {

    /**
     * Converts a report entity to a response DTO.
     *
     * @param report source report
     * @return response DTO
     */
    public ReportResponse toResponse(Report report) {
        return new ReportResponse(
                report.getId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getDetails(),
                report.getStatus(),
                report.getCreatedAt()
        );
    }
}
