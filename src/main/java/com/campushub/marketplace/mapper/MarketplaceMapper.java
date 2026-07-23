package com.campushub.marketplace.mapper;

import com.campushub.marketplace.dto.MarketplaceListingResponse;
import com.campushub.marketplace.entity.MarketplaceListing;
import com.campushub.marketplace.entity.MarketplaceListingImage;
import org.springframework.stereotype.Component;

/**
 * Maps marketplace entities to safe DTOs.
 */
@Component
public class MarketplaceMapper {

    public MarketplaceListingResponse toResponse(
            MarketplaceListing listing,
            long favoriteCount,
            boolean favorited,
            boolean revealContact,
            boolean ownedByCurrentUser
    ) {
        return new MarketplaceListingResponse(
                listing.getId(),
                listing.getSeller().getFullName(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getCategory(),
                listing.getPrice(),
                listing.getCurrency(),
                listing.getCondition(),
                listing.getLocation(),
                listing.getContactMethod(),
                revealContact ? listing.getContactValue() : null,
                listing.getImages().stream().map(MarketplaceListingImage::getImageUrl).toList(),
                listing.getStatus(),
                favoriteCount,
                favorited,
                ownedByCurrentUser,
                listing.getCreatedAt(),
                listing.getUpdatedAt()
        );
    }
}
