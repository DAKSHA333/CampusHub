package com.campushub.placement.mapper;

import com.campushub.placement.dto.CompanyResponse;
import com.campushub.placement.entity.Company;
import org.springframework.stereotype.Component;

/**
 * Maps company entities into response DTOs.
 */
@Component
public class CompanyMapper {

    /**
     * Converts a company entity to an API response.
     *
     * @param company source company
     * @return company response DTO
     */
    public CompanyResponse toResponse(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getWebsite(),
                company.getIndustry(),
                company.getDescription(),
                company.isActive(),
                company.getCreatedAt(),
                company.getUpdatedAt()
        );
    }
}
