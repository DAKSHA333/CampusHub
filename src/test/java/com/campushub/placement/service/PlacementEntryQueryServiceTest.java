package com.campushub.placement.service;

import com.campushub.exception.BusinessException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.placement.mapper.PlacementEntryMapper;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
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
class PlacementEntryQueryServiceTest {

    @Mock
    private PlacementEntryRepository placementEntryRepository;

    @Mock
    private CompanyRepository companyRepository;

    private PlacementEntryQueryService placementEntryQueryService;

    @BeforeEach
    void setUp() {
        placementEntryQueryService = new PlacementEntryQueryService(
                placementEntryRepository,
                companyRepository,
                new PlacementEntryMapper());
    }

    @Test
    void findCompanyEntriesShouldNormalizeFiltersAndUseNewestSort() {
        when(companyRepository.existsById(10L)).thenReturn(true);
        when(placementEntryRepository.findVisibleEntriesByCompany(
                eq(10L),
                eq(PlacementEntryType.OA),
                eq("SDE"),
                eq(2026),
                eq(3),
                eq(PlacementEntryStatus.APPROVED),
                any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(entry(100L, PlacementEntryType.OA))));

        var result = placementEntryQueryService.findCompanyEntries(10L, " oa ", " SDE ", 2026, 3, 0, 20);

        assertThat(result.getContent()).extracting("id").containsExactly(100L);
        verify(placementEntryRepository).findVisibleEntriesByCompany(
                eq(10L),
                eq(PlacementEntryType.OA),
                eq("SDE"),
                eq(2026),
                eq(3),
                eq(PlacementEntryStatus.APPROVED),
                eq(PageRequest.of(0, 20, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")))));
    }

    @Test
    void findCompanyEntriesShouldRejectInvalidTypeAndMissingCompany() {
        when(companyRepository.existsById(10L)).thenReturn(true);
        assertThatThrownBy(() -> placementEntryQueryService.findCompanyEntries(10L, "invalid", null, null, null, 0, 20))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Entry type must be one of OA, INTERVIEW, EXPERIENCE");

        when(companyRepository.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> placementEntryQueryService.findCompanyEntries(99L, null, null, null, null, 0, 20))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Company not found");
    }

    @Test
    void getEntryShouldReturnMappedDtoOr404() {
        when(placementEntryRepository.findByIdAndStatus(100L, PlacementEntryStatus.APPROVED))
                .thenReturn(Optional.of(entry(100L, PlacementEntryType.INTERVIEW)));
        when(placementEntryRepository.findByIdAndStatus(404L, PlacementEntryStatus.APPROVED))
                .thenReturn(Optional.empty());

        assertThat(placementEntryQueryService.getEntry(100L).entryType()).isEqualTo(PlacementEntryType.INTERVIEW);
        assertThatThrownBy(() -> placementEntryQueryService.getEntry(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Placement entry not found");
    }

    private PlacementEntry entry(Long id, PlacementEntryType type) {
        PlacementEntry entry = new PlacementEntry();
        ReflectionTestUtils.setField(entry, "id", id);
        ReflectionTestUtils.setField(entry, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(entry, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        entry.setCompany(company());
        entry.setEntryType(type);
        entry.setRole("SDE");
        entry.setGraduationYear(2026);
        entry.setDifficulty(3);
        entry.setTitle("Round details");
        entry.setContent("Useful details");
        entry.setStatus(PlacementEntryStatus.APPROVED);
        return entry;
    }

    private Company company() {
        Company company = new Company();
        ReflectionTestUtils.setField(company, "id", 10L);
        company.setName("OpenAI");
        company.setIndustry("Artificial Intelligence");
        return company;
    }
}
