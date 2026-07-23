package com.campushub.marketplace.dto;

import com.campushub.marketplace.entity.ContactMethod;
import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import com.campushub.marketplace.entity.MarketplaceListingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Safe marketplace listing response.
 */
public record MarketplaceListingResponse(
        Long id,
        String sellerName,
        String title,
        String description,
        MarketplaceCategory category,
        BigDecimal price,
        String currency,
        MarketplaceCondition condition,
        String location,
        ContactMethod contactMethod,
        String contactValue,
        List<String> imageUrls,
        MarketplaceListingStatus status,
        long favoriteCount,
        boolean favoritedByCurrentUser,
        boolean ownedByCurrentUser,
        Instant createdAt,
        Instant updatedAt
) {
}
