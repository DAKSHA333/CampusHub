package com.campushub.marketplace.repository;

import com.campushub.auth.entity.Role;
import com.campushub.marketplace.entity.ContactMethod;
import com.campushub.marketplace.entity.MarketplaceCategory;
import com.campushub.marketplace.entity.MarketplaceCondition;
import com.campushub.marketplace.entity.MarketplaceListing;
import com.campushub.marketplace.entity.MarketplaceListingStatus;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:marketplace_repository_nullable_filters;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.flyway.enabled=true",
        "spring.flyway.locations=classpath:db/migration",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MarketplaceListingRepositoryTest {

    @Autowired
    private MarketplaceListingRepository marketplaceListingRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void searchShouldAcceptNullSearchAndLocationFilters() {
        seedListing();

        var result = marketplaceListingRepository.search(
                MarketplaceListingStatus.ACTIVE,
                null,
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(0, 10));

        assertThat(result.getContent())
                .extracting(MarketplaceListing::getTitle)
                .containsExactly("Engineering Calculator");
    }

    private void seedListing() {
        MarketplaceListing listing = new MarketplaceListing();
        listing.setSeller(user("marketplace-null-filter@example.com"));
        listing.setTitle("Engineering Calculator");
        listing.setDescription("Gently used scientific calculator.");
        listing.setCategory(MarketplaceCategory.ELECTRONICS);
        listing.setPrice(new BigDecimal("1200.00"));
        listing.setCondition(MarketplaceCondition.GOOD);
        listing.setLocation("Main Campus");
        listing.setContactMethod(ContactMethod.EMAIL);
        listing.setContactValue("seller@example.com");
        listing.setStatus(MarketplaceListingStatus.ACTIVE);
        marketplaceListingRepository.saveAndFlush(listing);
    }

    private User user(String email) {
        User user = new User();
        user.setFullName("Repository Tester");
        user.setEmail(email);
        user.setPassword("Password123");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(true);
        return userRepository.saveAndFlush(user);
    }
}
