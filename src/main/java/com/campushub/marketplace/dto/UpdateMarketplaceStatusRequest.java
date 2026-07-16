package com.campushub.marketplace.dto;

import com.campushub.marketplace.entity.MarketplaceListingStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request to update listing status.
 */
public record UpdateMarketplaceStatusRequest(@NotNull MarketplaceListingStatus status) {
}
