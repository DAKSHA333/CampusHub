package com.campushub.marketplace.repository;

import com.campushub.marketplace.entity.MarketplaceFavorite;
import com.campushub.marketplace.entity.MarketplaceListing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Persistence access for marketplace favorites.
 */
public interface MarketplaceFavoriteRepository extends JpaRepository<MarketplaceFavorite, Long> {

    Optional<MarketplaceFavorite> findByListingIdAndUserId(Long listingId, Long userId);

    long countByListingId(Long listingId);

    void deleteByListingIdAndUserId(Long listingId, Long userId);

    @EntityGraph(attributePaths = {"listing", "listing.seller", "listing.images"})
    Page<MarketplaceFavorite> findByUserId(Long userId, Pageable pageable);
}
