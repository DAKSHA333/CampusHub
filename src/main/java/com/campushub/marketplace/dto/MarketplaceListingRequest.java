package com.campushub.marketplace.dto;

import com.campushub.marketplace.entity.ContactMethod;
import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request to create or update a marketplace listing.
 */
public record MarketplaceListingRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 5000) String description,
        @NotNull MarketplaceCategory category,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @Size(min = 3, max = 3) String currency,
        @NotNull MarketplaceCondition condition,
        @Size(max = 150) String location,
        @NotNull ContactMethod contactMethod,
        @NotBlank @Size(max = 255) String contactValue,
        List<@URL @Size(max = 1000) String> imageUrls
) {
}
