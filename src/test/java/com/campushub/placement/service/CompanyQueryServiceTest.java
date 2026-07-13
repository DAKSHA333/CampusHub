package com.campushub.placement.service;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.entity.Company;
import com.campushub.placement.mapper.CompanyMapper;
import com.campushub.placement.repository.CompanyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanyQueryServiceTest {

    @Mock
    private CompanyRepository companyRepository;

    private CompanyQueryService companyQueryService;

    @BeforeEach
    void setUp() {
        companyQueryService = new CompanyQueryService(companyRepository, new CompanyMapper());
    }

    @Test
    void findCompaniesShouldNormalizeBlankSearchAndUseStableSort() {
        when(companyRepository.findAll(any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(company(1L, "OpenAI"))));

        var result = companyQueryService.findCompanies("   ", 0, 20);

        assertThat(result.getContent()).extracting("name").containsExactly("OpenAI");
        verify(companyRepository).findAll(PageRequest.of(0, 20,
                Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))));
    }

    @Test
    void findCompaniesShouldSearchByTrimmedName() {
        when(companyRepository.findByNameContainingIgnoreCase(eq("open"), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(company(1L, "OpenAI"))));

        var result = companyQueryService.findCompanies(" open ", 0, 20);

        assertThat(result.getContent()).extracting("name").containsExactly("OpenAI");
        verify(companyRepository).findByNameContainingIgnoreCase(eq("open"), any(PageRequest.class));
    }

    @Test
    void getCompanyShouldReturnMappedDtoOrThrow404() {
        when(companyRepository.findById(1L)).thenReturn(Optional.of(company(1L, "OpenAI")));
        when(companyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(companyQueryService.getCompany(1L).name()).isEqualTo("OpenAI");
        assertThatThrownBy(() -> companyQueryService.getCompany(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Company not found");
    }

    private Company company(Long id, String name) {
        Company company = new Company();
        ReflectionTestUtils.setField(company, "id", id);
        ReflectionTestUtils.setField(company, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(company, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        company.setName(name);
        company.setWebsite("https://example.com");
        company.setIndustry("Technology");
        company.setDescription("Company profile");
        return company;
    }
}
