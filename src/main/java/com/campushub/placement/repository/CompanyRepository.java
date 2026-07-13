package com.campushub.placement.repository;

import com.campushub.placement.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for placement company directory records.
 */
public interface CompanyRepository extends JpaRepository<Company, Long> {

    /**
     * Searches companies by name using a case-insensitive partial match.
     *
     * @param name company name fragment
     * @param pageable pagination information
     * @return matching companies
     */
    Page<Company> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
