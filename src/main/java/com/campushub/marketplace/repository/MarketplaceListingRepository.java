package com.campushub.marketplace.repository;

import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import com.campushub.marketplace.entity.MarketplaceListing;
import com.campushub.marketplace.entity.MarketplaceListingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Persistence access for marketplace listings.
 */
public interface MarketplaceListingRepository extends JpaRepository<MarketplaceListing, Long> {

    @EntityGraph(attributePaths = {"seller", "images"})
    @Query("""
            select distinct listing
            from MarketplaceListing listing
            where (:status is null or listing.status = :status)
              and (:category is null or listing.category = :category)
              and (:condition is null or listing.condition = :condition)
              and (:minimumPrice is null or listing.price >= :minimumPrice)
              and (:maximumPrice is null or listing.price <= :maximumPrice)
              and (:location is null or lower(coalesce(listing.location, '')) like lower(concat('%', cast(:location as string), '%')))
              and (:search is null or lower(listing.title) like lower(concat('%', cast(:search as string), '%'))
                    or lower(listing.description) like lower(concat('%', cast(:search as string), '%')))
            """)
    Page<MarketplaceListing> search(
            @Param("status") MarketplaceListingStatus status,
            @Param("category") MarketplaceCategory category,
            @Param("condition") MarketplaceCondition condition,
            @Param("minimumPrice") BigDecimal minimumPrice,
            @Param("maximumPrice") BigDecimal maximumPrice,
            @Param("location") String location,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"seller", "images"})
    Optional<MarketplaceListing> findWithSellerAndImagesById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select listing from MarketplaceListing listing where listing.id = :id")
    Optional<MarketplaceListing> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"seller", "images"})
    Page<MarketplaceListing> findBySellerId(Long sellerId, Pageable pageable);
}
