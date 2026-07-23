package com.campushub.marketplace.service;

import com.campushub.auth.entity.Role;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.features.FeatureFlagService;
import com.campushub.marketplace.dto.MarketplaceListingRequest;
import com.campushub.marketplace.dto.MarketplaceListingResponse;
import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import com.campushub.marketplace.entity.MarketplaceFavorite;
import com.campushub.marketplace.entity.MarketplaceListing;
import com.campushub.marketplace.entity.MarketplaceListingImage;
import com.campushub.marketplace.entity.MarketplaceListingStatus;
import com.campushub.marketplace.mapper.MarketplaceMapper;
import com.campushub.marketplace.repository.MarketplaceFavoriteRepository;
import com.campushub.marketplace.repository.MarketplaceListingRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Marketplace listing and favorite workflows.
 */
@Service
public class MarketplaceService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 12;
    public static final int MAX_SIZE = 50;

    private final MarketplaceListingRepository listingRepository;
    private final MarketplaceFavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final VerifiedAccountGuard verifiedAccountGuard;
    private final FeatureFlagService featureFlagService;
    private final MarketplaceMapper mapper;

    public MarketplaceService(
            MarketplaceListingRepository listingRepository,
            MarketplaceFavoriteRepository favoriteRepository,
            UserRepository userRepository,
            VerifiedAccountGuard verifiedAccountGuard,
            FeatureFlagService featureFlagService,
            MarketplaceMapper mapper
    ) {
        this.listingRepository = listingRepository;
        this.favoriteRepository = favoriteRepository;
        this.userRepository = userRepository;
        this.verifiedAccountGuard = verifiedAccountGuard;
        this.featureFlagService = featureFlagService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public Page<MarketplaceListingResponse> list(
            MarketplaceCategory category,
            MarketplaceCondition condition,
            BigDecimal minimumPrice,
            BigDecimal maximumPrice,
            String location,
            String search,
            MarketplaceListingStatus status,
            int page,
            int size,
            String email
    ) {
        featureFlagService.requireMarketplace();
        User current = email == null ? null : userRepository.findByEmailIgnoreCase(email).orElse(null);
        MarketplaceListingStatus effectiveStatus = status == null ? MarketplaceListingStatus.ACTIVE : status;
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
        return listingRepository.search(effectiveStatus, category, condition, minimumPrice, maximumPrice, normalize(location), normalize(search), pageable)
                .map(listing -> toResponse(listing, current));
    }

    @Transactional(readOnly = true)
    public MarketplaceListingResponse get(Long id, String email) {
        featureFlagService.requireMarketplace();
        User current = email == null ? null : userRepository.findByEmailIgnoreCase(email).orElse(null);
        MarketplaceListing listing = listingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Marketplace listing not found"));
        if (listing.getStatus() == MarketplaceListingStatus.REMOVED) {
            throw new ResourceNotFoundException("Marketplace listing not found");
        }
        return toResponse(listing, current);
    }

    @Transactional
    public MarketplaceListingResponse create(MarketplaceListingRequest request, String email) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        MarketplaceListing listing = new MarketplaceListing();
        listing.setSeller(user);
        apply(listing, request);
        listing.setStatus(MarketplaceListingStatus.ACTIVE);
        return toResponse(listingRepository.save(listing), user);
    }

    @Transactional
    public MarketplaceListingResponse update(Long id, MarketplaceListingRequest request, String email) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        MarketplaceListing listing = listingRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Marketplace listing not found"));
        ensureCanModify(listing, user);
        apply(listing, request);
        return toResponse(listing, user);
    }

    @Transactional
    public void close(Long id, String email) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        MarketplaceListing listing = listingRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Marketplace listing not found"));
        ensureCanModify(listing, user);
        listing.setStatus(MarketplaceListingStatus.CLOSED);
    }

    @Transactional
    public MarketplaceListingResponse updateStatus(Long id, MarketplaceListingStatus status, String email) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        MarketplaceListing listing = listingRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Marketplace listing not found"));
        ensureCanModify(listing, user);
        listing.setStatus(status);
        return toResponse(listing, user);
    }

    @Transactional
    public MarketplaceListingResponse favorite(Long id, String email) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        MarketplaceListing listing = listingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Marketplace listing not found"));
        if (favoriteRepository.findByListingIdAndUserId(id, user.getId()).isEmpty()) {
            MarketplaceFavorite favorite = new MarketplaceFavorite();
            favorite.setListing(listing);
            favorite.setUser(user);
            try {
                favoriteRepository.saveAndFlush(favorite);
            } catch (DataIntegrityViolationException ignored) {
                // Unique constraint makes duplicate favorites idempotent.
            }
        }
        return toResponse(listing, user);
    }

    @Transactional
    public void removeFavorite(Long id, String email) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        if (!listingRepository.existsById(id)) {
            throw new ResourceNotFoundException("Marketplace listing not found");
        }
        favoriteRepository.deleteByListingIdAndUserId(id, user.getId());
    }

    @Transactional(readOnly = true)
    public Page<MarketplaceListingResponse> myListings(String email, int page, int size) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        return listingRepository.findBySellerId(user.getId(), PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(listing -> toResponse(listing, user));
    }

    @Transactional(readOnly = true)
    public Page<MarketplaceListingResponse> myFavorites(String email, int page, int size) {
        featureFlagService.requireMarketplace();
        User user = currentUser(email);
        return favoriteRepository.findByUserId(user.getId(), PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(favorite -> toResponse(favorite.getListing(), user));
    }

    private MarketplaceListingResponse toResponse(MarketplaceListing listing, User current) {
        boolean reveal = current != null && current.isVerified();
        boolean favorited = current != null && favoriteRepository.findByListingIdAndUserId(listing.getId(), current.getId()).isPresent();
        boolean ownedByCurrentUser = current != null && listing.getSeller().getId().equals(current.getId());
        long favoriteCount = favoriteRepository.countByListingId(listing.getId());
        return mapper.toResponse(listing, favoriteCount, favorited, reveal, ownedByCurrentUser);
    }

    private void apply(MarketplaceListing listing, MarketplaceListingRequest request) {
        listing.setTitle(trim(request.title()));
        listing.setDescription(trim(request.description()));
        listing.setCategory(request.category());
        listing.setPrice(request.price());
        listing.setCurrency(normalize(request.currency()) == null ? "INR" : trim(request.currency()).toUpperCase());
        listing.setCondition(request.condition());
        listing.setLocation(normalize(request.location()));
        listing.setContactMethod(request.contactMethod());
        listing.setContactValue(trim(request.contactValue()));
        listing.getImages().clear();
        List<String> urls = request.imageUrls() == null ? List.of() : request.imageUrls();
        for (int i = 0; i < urls.size(); i++) {
            listing.getImages().add(new MarketplaceListingImage(listing, urls.get(i).trim(), i));
        }
    }

    private void ensureCanModify(MarketplaceListing listing, User user) {
        if (listing.getSeller().getId().equals(user.getId()) || user.getRole() == Role.ADMIN || user.getRole() == Role.MODERATOR) {
            return;
        }
        throw new ForbiddenException("Only the seller, moderator, or admin may modify this listing");
    }

    private User currentUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String normalize(String value) {
        String trimmed = value == null ? null : value.trim();
        return trimmed == null || trimmed.isBlank() ? null : trimmed;
    }

    private String trim(String value) {
        return value.trim();
    }
}
