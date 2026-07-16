package com.campushub.placement.service;

import com.campushub.auth.entity.Role;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.PlacementEntryCreateRequest;
import com.campushub.placement.dto.PlacementEntryUpdateRequest;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.entity.PlacementEntryType;
import com.campushub.placement.mapper.PlacementEntryMapper;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlacementEntryServiceTest {

    @Mock
    private PlacementEntryRepository placementEntryRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private UserRepository userRepository;

    private PlacementEntryService placementEntryService;

    @BeforeEach
    void setUp() {
        placementEntryService = new PlacementEntryService(
                placementEntryRepository,
                companyRepository,
                userRepository,
                new VerifiedAccountGuard(),
                new PlacementEntryMapper());
    }

    @Test
    void createEntryShouldSupportEveryTypeAndUseAuthenticatedUser() {
        User user = user();
        Company company = company();
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(companyRepository.findById(10L)).thenReturn(Optional.of(company));
        when(placementEntryRepository.saveAndFlush(any(PlacementEntry.class)))
                .thenAnswer(invocation -> savedEntry(invocation.getArgument(0)));

        for (PlacementEntryType type : PlacementEntryType.values()) {
            var response = placementEntryService.createEntry(
                    10L,
                    new PlacementEntryCreateRequest(type, " SDE Intern ", 2026, 3, " OA Round ", " Good practice "),
                    "student@example.com");

            assertThat(response.entryType()).isEqualTo(type);
            assertThat(response.role()).isEqualTo("SDE Intern");
            assertThat(response.title()).isEqualTo("OA Round");
            assertThat(response.content()).isEqualTo("Good practice");
            assertThat(response.status()).isEqualTo(PlacementEntryStatus.APPROVED);
            assertThat(response.helpfulCount()).isZero();
        }

        ArgumentCaptor<PlacementEntry> captor = ArgumentCaptor.forClass(PlacementEntry.class);
        verify(placementEntryRepository, org.mockito.Mockito.times(3)).saveAndFlush(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(entry -> {
            assertThat(entry.getUser()).isSameAs(user);
            assertThat(entry.getCompany()).isSameAs(company);
        });
    }

    @Test
    void createEntryShouldReturn404ForMissingCompanyOrUser() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> placementEntryService.createEntry(10L, validRequest(), "missing@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authenticated user not found");

        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user()));
        when(companyRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> placementEntryService.createEntry(99L, validRequest(), "student@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Company not found");
    }

    @Test
    void updateEntryShouldPersistEveryEditableFieldAndKeepProtectedFields() {
        User owner = user(1L, "student@example.com");
        Company originalCompany = company();
        PlacementEntry entry = entry(owner, originalCompany);
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(owner));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));
        when(placementEntryRepository.save(any(PlacementEntry.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = placementEntryService.updateEntry(
                100L,
                new PlacementEntryUpdateRequest(
                        PlacementEntryType.INTERVIEW,
                        " Software Engineer ",
                        2027,
                        4,
                        " Technical Round ",
                        " DSA and project discussion "),
                "student@example.com");

        assertThat(response.entryType()).isEqualTo(PlacementEntryType.INTERVIEW);
        assertThat(response.role()).isEqualTo("Software Engineer");
        assertThat(response.graduationYear()).isEqualTo(2027);
        assertThat(response.difficulty()).isEqualTo(4);
        assertThat(response.title()).isEqualTo("Technical Round");
        assertThat(response.content()).isEqualTo("DSA and project discussion");
        assertThat(entry.getUser()).isSameAs(owner);
        assertThat(entry.getCompany()).isSameAs(originalCompany);
        assertThat(entry.getStatus()).isEqualTo(PlacementEntryStatus.APPROVED);
        assertThat(entry.getHelpfulCount()).isEqualTo(7);
    }

    @Test
    void updateEntryShouldReturn404Or403() {
        User owner = user(1L, "student@example.com");
        User other = user(2L, "other@example.com");
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(owner));
        when(placementEntryRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> placementEntryService.updateEntry(404L, validUpdateRequest(), "student@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Placement entry not found");

        when(userRepository.findByEmailIgnoreCase("other@example.com")).thenReturn(Optional.of(other));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry(owner, company())));

        assertThatThrownBy(() -> placementEntryService.updateEntry(100L, validUpdateRequest(), "other@example.com"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Only the placement entry contributor may modify this entry");
    }

    @Test
    void deleteEntryShouldDeleteOnlyOwnedEntries() {
        User owner = user(1L, "student@example.com");
        User other = user(2L, "other@example.com");
        PlacementEntry entry = entry(owner, company());
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(owner));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));

        placementEntryService.deleteEntry(100L, "student@example.com");
        verify(placementEntryRepository).delete(entry);

        when(userRepository.findByEmailIgnoreCase("other@example.com")).thenReturn(Optional.of(other));
        when(placementEntryRepository.findById(101L)).thenReturn(Optional.of(entry));
        assertThatThrownBy(() -> placementEntryService.deleteEntry(101L, "other@example.com"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Only the placement entry contributor may modify this entry");

        when(placementEntryRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> placementEntryService.deleteEntry(404L, "student@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Placement entry not found");
    }

    private PlacementEntryCreateRequest validRequest() {
        return new PlacementEntryCreateRequest(PlacementEntryType.OA, "SDE", 2026, 3, "OA", "Useful content");
    }

    private PlacementEntryUpdateRequest validUpdateRequest() {
        return new PlacementEntryUpdateRequest(PlacementEntryType.OA, "SDE", 2026, 3, "OA", "Useful content");
    }

    private PlacementEntry savedEntry(PlacementEntry entry) {
        ReflectionTestUtils.setField(entry, "id", 100L);
        ReflectionTestUtils.setField(entry, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(entry, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        return entry;
    }

    private Company company() {
        Company company = new Company();
        ReflectionTestUtils.setField(company, "id", 10L);
        ReflectionTestUtils.setField(company, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(company, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        company.setName("OpenAI");
        company.setIndustry("Artificial Intelligence");
        return company;
    }

    private User user() {
        return user(1L, "student@example.com");
    }

    private User user(Long id, String email) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setFullName("Test Student");
        user.setEmail(email);
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(true);
        return user;
    }

    private PlacementEntry entry(User user, Company company) {
        PlacementEntry entry = new PlacementEntry();
        ReflectionTestUtils.setField(entry, "id", 100L);
        ReflectionTestUtils.setField(entry, "createdAt", Instant.parse("2026-07-11T00:00:00Z"));
        ReflectionTestUtils.setField(entry, "updatedAt", Instant.parse("2026-07-11T00:00:00Z"));
        entry.setUser(user);
        entry.setCompany(company);
        entry.setEntryType(PlacementEntryType.OA);
        entry.setRole("SDE Intern");
        entry.setGraduationYear(2026);
        entry.setDifficulty(3);
        entry.setTitle("OA Round");
        entry.setContent("Useful content");
        entry.setStatus(PlacementEntryStatus.APPROVED);
        entry.setHelpfulCount(7);
        return entry;
    }
}
