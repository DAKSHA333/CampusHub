package com.campushub.admin.service;

import com.campushub.admin.repository.AdminAnalyticsRepository;
import com.campushub.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminAnalyticsServiceTest {

    private final AdminAnalyticsRepository repository = mock(AdminAnalyticsRepository.class);
    private final AdminAnalyticsService service = new AdminAnalyticsService(
            repository,
            Clock.fixed(Instant.parse("2026-07-12T12:00:00Z"), ZoneOffset.UTC)
    );

    @Test
    void shouldDefaultToThirtyUtcDaysAndZeroFillReportSeries() {
        when(repository.usersByRole()).thenReturn(List.of());
        when(repository.usersByStatus()).thenReturn(List.of());
        when(repository.placementEntriesByType()).thenReturn(List.of());
        when(repository.reportsByStatus()).thenReturn(List.of());
        when(repository.averageOverallRating()).thenReturn(new BigDecimal("4.245"));
        when(repository.reportsCreatedDaily(any(), any())).thenReturn(List.of(
                new AdminAnalyticsRepository.DailyCountRow(LocalDate.parse("2026-07-11"), 2)
        ));
        when(repository.count(anyString())).thenReturn(0L);
        when(repository.countCreatedInRange(anyString(), any(), any())).thenReturn(0L);

        var response = service.getSummary(null, null);

        assertThat(response.from()).isEqualTo(LocalDate.parse("2026-06-13"));
        assertThat(response.to()).isEqualTo(LocalDate.parse("2026-07-12"));
        assertThat(response.generatedAt()).isEqualTo(Instant.parse("2026-07-12T12:00:00Z"));
        assertThat(response.averageOverallRating()).isEqualByComparingTo("4.25");
        assertThat(response.reportsCreatedDaily()).hasSize(30);
        assertThat(response.reportsCreatedDaily())
                .filteredOn(bucket -> bucket.date().equals(LocalDate.parse("2026-07-10")))
                .singleElement()
                .extracting("count")
                .isEqualTo(0L);
        assertThat(response.reportsCreatedDaily())
                .filteredOn(bucket -> bucket.date().equals(LocalDate.parse("2026-07-11")))
                .singleElement()
                .extracting("count")
                .isEqualTo(2L);
    }

    @Test
    void shouldRejectInvalidRanges() {
        assertThatThrownBy(() -> service.getSummary(LocalDate.parse("2026-07-12"), LocalDate.parse("2026-07-01")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("from must be before or equal to to");

        assertThatThrownBy(() -> service.getSummary(LocalDate.parse("2025-01-01"), LocalDate.parse("2026-07-12")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Date range must be at most 365 days");
    }
}
