package com.campushub.features;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeatureFlagServiceTest {

    @Test
    void publicFlagsShouldExposeSafeModuleStates() {
        FeatureProperties properties = new FeatureProperties();
        properties.setNotes(true);
        properties.setEvents(true);
        properties.setMarketplace(false);

        FeatureFlagsResponse response = new FeatureFlagService(properties).publicFlags();

        assertThat(response.features())
                .containsEntry("notes", true)
                .containsEntry("events", true)
                .containsEntry("marketplace", false)
                .containsKey("aiSummaries");
    }

    @Test
    void disabledFeatureShouldThrowStableException() {
        FeatureProperties properties = new FeatureProperties();
        properties.setEvents(false);

        FeatureFlagService service = new FeatureFlagService(properties);

        assertThatThrownBy(service::requireEvents)
                .isInstanceOf(FeatureDisabledException.class)
                .hasMessage("The events feature is currently unavailable");
    }
}
