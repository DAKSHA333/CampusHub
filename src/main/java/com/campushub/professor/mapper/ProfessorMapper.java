package com.campushub.professor.mapper;

import com.campushub.professor.dto.ProfessorResponse;
import com.campushub.professor.entity.Professor;
import org.springframework.stereotype.Component;

/**
 * Maps professor entities into response DTOs.
 */
@Component
public class ProfessorMapper {

    /**
     * Converts a professor entity to an API response.
     *
     * @param professor source professor
     * @return professor response DTO
     */
    public ProfessorResponse toResponse(Professor professor) {
        return new ProfessorResponse(
                professor.getId(),
                professor.getFullName(),
                professor.getDepartment(),
                professor.getDesignation(),
                professor.getEmail(),
                professor.getBio(),
                professor.getAverageRating(),
                professor.getReviewCount(),
                professor.isActive(),
                professor.getCreatedAt(),
                professor.getUpdatedAt()
        );
    }
}
