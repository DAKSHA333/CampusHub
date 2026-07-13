package com.campushub.placement.service;

import com.campushub.exception.BusinessException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.PlacementEntryResponse;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.placement.mapper.PlacementEntryMapper;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Read-only query service for placement entry browsing.
 */
@Service
@Transactional(readOnly = true)
public class PlacementEntryQueryService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private static final Sort NEWEST_FIRST_SORT = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    private static final String SUPPORTED_TYPES = Arrays.stream(PlacementEntryType.values())
            .map(Enum::name)
            .collect(Collectors.joining(", "));

    private final PlacementEntryRepository placementEntryRepository;
    private final CompanyRepository companyRepository;
    private final PlacementEntryMapper placementEntryMapper;

    /**
     * Creates the service.
     *
     * @param placementEntryRepository placement entry repository
     * @param companyRepository company repository
     * @param placementEntryMapper placement entry mapper
     */
    public PlacementEntryQueryService(
            PlacementEntryRepository placementEntryRepository,
            CompanyRepository companyRepository,
            PlacementEntryMapper placementEntryMapper
    ) {
        this.placementEntryRepository = placementEntryRepository;
        this.companyRepository = companyRepository;
        this.placementEntryMapper = placementEntryMapper;
    }

    /**
     * Finds visible placement entries for a company.
     *
     * @param companyId company identifier
     * @param type optional entry type filter
     * @param role optional role filter
     * @param graduationYear optional graduation year filter
     * @param difficulty optional difficulty filter
     * @param page page index
     * @param size page size
     * @return placement entry page
     */
    public Page<PlacementEntryResponse> findCompanyEntries(
            Long companyId,
            String type,
            String role,
            Integer graduationYear,
            Integer difficulty,
            int page,
            int size
    ) {
        ensureCompanyExists(companyId);
        return placementEntryRepository.findVisibleEntriesByCompany(
                        companyId,
                        parseType(type),
                        normalize(role),
                        graduationYear,
                        difficulty,
                        PlacementEntryStatus.APPROVED,
                        PageRequest.of(page, size, NEWEST_FIRST_SORT))
                .map(placementEntryMapper::toResponse);
    }

    /**
     * Finds a visible placement entry by id.
     *
     * @param entryId placement entry identifier
     * @return placement entry response
     */
    public PlacementEntryResponse getEntry(Long entryId) {
        return placementEntryRepository.findByIdAndStatus(entryId, PlacementEntryStatus.APPROVED)
                .map(placementEntryMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Placement entry not found"));
    }

    private void ensureCompanyExists(Long companyId) {
        if (!companyRepository.existsById(companyId)) {
            throw new ResourceNotFoundException("Company not found");
        }
    }

    private PlacementEntryType parseType(String type) {
        String normalized = normalize(type);
        if (normalized == null) {
            return null;
        }
        try {
            return PlacementEntryType.valueOf(normalized.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("Entry type must be one of " + SUPPORTED_TYPES);
        }
    }

    private String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
