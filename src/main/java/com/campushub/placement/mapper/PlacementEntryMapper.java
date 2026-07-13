package com.campushub.placement.mapper;

import com.campushub.placement.dto.PlacementCompanySummaryResponse;
import com.campushub.placement.dto.PlacementEntryResponse;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import org.springframework.stereotype.Component;

/**
 * Maps placement entry entities into API DTOs.
 */
@Component
public class PlacementEntryMapper {

    /**
     * Converts a placement entry entity to an API response.
     *
     * @param entry source placement entry
     * @return placement entry response DTO
     */
    public PlacementEntryResponse toResponse(PlacementEntry entry) {
        Company company = entry.getCompany();
        return new PlacementEntryResponse(
                entry.getId(),
                new PlacementCompanySummaryResponse(company.getId(), company.getName(), company.getIndustry()),
                entry.getEntryType(),
                entry.getRole(),
                entry.getGraduationYear(),
                entry.getDifficulty(),
                entry.getTitle(),
                entry.getContent(),
                entry.getStatus(),
                entry.getHelpfulCount(),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }
}
