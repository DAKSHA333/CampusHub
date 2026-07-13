package com.campushub.placement.service;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.CompanyResponse;
import com.campushub.placement.entity.Company;
import com.campushub.placement.mapper.CompanyMapper;
import com.campushub.placement.repository.CompanyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only query service for the placement company directory.
 */
@Service
@Transactional(readOnly = true)
public class CompanyQueryService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private static final Sort COMPANY_SORT = Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));

    private final CompanyRepository companyRepository;
    private final CompanyMapper companyMapper;

    /**
     * Creates the service.
     *
     * @param companyRepository company repository
     * @param companyMapper company mapper
     */
    public CompanyQueryService(CompanyRepository companyRepository, CompanyMapper companyMapper) {
        this.companyRepository = companyRepository;
        this.companyMapper = companyMapper;
    }

    /**
     * Finds companies using an optional name search.
     *
     * @param search optional company name search
     * @param page page index
     * @param size page size
     * @return matching companies
     */
    public Page<CompanyResponse> findCompanies(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, COMPANY_SORT);
        String normalizedSearch = normalize(search);

        Page<Company> companies = normalizedSearch == null
                ? companyRepository.findAll(pageable)
                : companyRepository.findByNameContainingIgnoreCase(normalizedSearch, pageable);

        return companies.map(companyMapper::toResponse);
    }

    /**
     * Finds a company by id.
     *
     * @param id company identifier
     * @return company response
     */
    public CompanyResponse getCompany(Long id) {
        return companyRepository.findById(id)
                .map(companyMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
    }

    private String normalize(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
