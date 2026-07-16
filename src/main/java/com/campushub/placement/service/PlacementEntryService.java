package com.campushub.placement.service;

import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.dto.PlacementEntryCreateRequest;
import com.campushub.placement.dto.PlacementEntryResponse;
import com.campushub.placement.dto.PlacementEntryUpdateRequest;
import com.campushub.placement.entity.Company;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.entity.PlacementEntryStatus;
import com.campushub.placement.mapper.PlacementEntryMapper;
import com.campushub.placement.repository.CompanyRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Write workflow for placement entries.
 */
@Service
public class PlacementEntryService {

    private final PlacementEntryRepository placementEntryRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final VerifiedAccountGuard verifiedAccountGuard;
    private final PlacementEntryMapper placementEntryMapper;

    /**
     * Creates the service.
     *
     * @param placementEntryRepository placement entry repository
     * @param companyRepository company repository
     * @param userRepository user repository
     * @param verifiedAccountGuard verified-account guard
     * @param placementEntryMapper placement entry mapper
     */
    public PlacementEntryService(
            PlacementEntryRepository placementEntryRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository,
            VerifiedAccountGuard verifiedAccountGuard,
            PlacementEntryMapper placementEntryMapper
    ) {
        this.placementEntryRepository = placementEntryRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.verifiedAccountGuard = verifiedAccountGuard;
        this.placementEntryMapper = placementEntryMapper;
    }

    /**
     * Creates a placement entry for the authenticated user.
     *
     * @param companyId company identifier
     * @param request request payload
     * @param authenticatedEmail authenticated principal email
     * @return created placement entry
     */
    @Transactional
    public PlacementEntryResponse createEntry(Long companyId, PlacementEntryCreateRequest request, String authenticatedEmail) {
        User user = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
        verifiedAccountGuard.requireVerified(user);
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        PlacementEntry entry = new PlacementEntry();
        entry.setUser(user);
        entry.setCompany(company);
        entry.setEntryType(request.entryType());
        entry.setRole(trimRequired(request.role()));
        entry.setGraduationYear(request.graduationYear());
        entry.setDifficulty(request.difficulty());
        entry.setTitle(trimRequired(request.title()));
        entry.setContent(trimRequired(request.content()));
        entry.setStatus(PlacementEntryStatus.APPROVED);
        entry.setHelpfulCount(0);

        return placementEntryMapper.toResponse(placementEntryRepository.saveAndFlush(entry));
    }

    /**
     * Updates an owned placement entry.
     *
     * @param entryId placement entry identifier
     * @param request request payload
     * @param authenticatedEmail authenticated principal email
     * @return updated placement entry
     */
    @Transactional
    public PlacementEntryResponse updateEntry(Long entryId, PlacementEntryUpdateRequest request, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        PlacementEntry entry = placementEntryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement entry not found"));
        ensureOwner(entry, user);

        applyEditableFields(entry, request.entryType(), request.role(), request.graduationYear(),
                request.difficulty(), request.title(), request.content());
        return placementEntryMapper.toResponse(placementEntryRepository.save(entry));
    }

    /**
     * Deletes an owned placement entry.
     *
     * @param entryId placement entry identifier
     * @param authenticatedEmail authenticated principal email
     */
    @Transactional
    public void deleteEntry(Long entryId, String authenticatedEmail) {
        User user = currentUser(authenticatedEmail);
        verifiedAccountGuard.requireVerified(user);
        PlacementEntry entry = placementEntryRepository.findById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement entry not found"));
        ensureOwner(entry, user);
        placementEntryRepository.delete(entry);
    }

    private void applyEditableFields(
            PlacementEntry entry,
            com.campushub.placement.entity.PlacementEntryType entryType,
            String role,
            Integer graduationYear,
            Integer difficulty,
            String title,
            String content
    ) {
        entry.setEntryType(entryType);
        entry.setRole(trimRequired(role));
        entry.setGraduationYear(graduationYear);
        entry.setDifficulty(difficulty);
        entry.setTitle(trimRequired(title));
        entry.setContent(trimRequired(content));
    }

    private void ensureOwner(PlacementEntry entry, User user) {
        if (!entry.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Only the placement entry contributor may modify this entry");
        }
    }

    private User currentUser(String authenticatedEmail) {
        return userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String trimRequired(String value) {
        return value.trim();
    }
}
