package com.campushub.admin.service;

import com.campushub.admin.dto.AdminAnalyticsDailyCountResponse;
import com.campushub.admin.dto.AdminAnalyticsSummaryResponse;
import com.campushub.admin.repository.AdminAnalyticsRepository;
import com.campushub.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Read-only admin analytics use cases.
 */
@Service
public class AdminAnalyticsService {

    public static final int DEFAULT_DAYS = 30;
    public static final int MAX_DAYS = 365;

    private final AdminAnalyticsRepository adminAnalyticsRepository;
    private final Clock clock;

    public AdminAnalyticsService(AdminAnalyticsRepository adminAnalyticsRepository, Clock clock) {
        this.adminAnalyticsRepository = adminAnalyticsRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AdminAnalyticsSummaryResponse getSummary(LocalDate from, LocalDate to) {
        DateRange range = resolveRange(from, to);
        return new AdminAnalyticsSummaryResponse(
                range.from(),
                range.to(),
                Instant.now(clock),
                adminAnalyticsRepository.count("users"),
                adminAnalyticsRepository.countCreatedInRange("users", range.fromInclusive(), range.toExclusive()),
                adminAnalyticsRepository.usersByRole(),
                adminAnalyticsRepository.usersByStatus(),
                adminAnalyticsRepository.count("professors"),
                adminAnalyticsRepository.count("courses"),
                adminAnalyticsRepository.count("reviews"),
                adminAnalyticsRepository.countCreatedInRange("reviews", range.fromInclusive(), range.toExclusive()),
                roundedAverage(adminAnalyticsRepository.averageOverallRating()),
                adminAnalyticsRepository.count("companies"),
                adminAnalyticsRepository.count("placement_entries"),
                adminAnalyticsRepository.countCreatedInRange("placement_entries", range.fromInclusive(), range.toExclusive()),
                adminAnalyticsRepository.placementEntriesByType(),
                adminAnalyticsRepository.count("helpful_votes"),
                adminAnalyticsRepository.count("reports"),
                adminAnalyticsRepository.countCreatedInRange("reports", range.fromInclusive(), range.toExclusive()),
                adminAnalyticsRepository.pendingReports(),
                adminAnalyticsRepository.reportsByStatus(),
                adminAnalyticsRepository.moderationActionsInRange(range.fromInclusive(), range.toExclusive()),
                reportDailySeries(range)
        );
    }

    private DateRange resolveRange(LocalDate from, LocalDate to) {
        LocalDate resolvedTo = to == null ? LocalDate.now(clock.withZone(ZoneOffset.UTC)) : to;
        LocalDate resolvedFrom = from == null ? resolvedTo.minusDays(DEFAULT_DAYS - 1L) : from;

        if (resolvedFrom.isAfter(resolvedTo)) {
            throw new BusinessException("from must be before or equal to to");
        }

        long daysInclusive = ChronoUnit.DAYS.between(resolvedFrom, resolvedTo) + 1;
        if (daysInclusive > MAX_DAYS) {
            throw new BusinessException("Date range must be at most " + MAX_DAYS + " days");
        }

        Instant fromInclusive = resolvedFrom.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant toExclusive = resolvedTo.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return new DateRange(resolvedFrom, resolvedTo, fromInclusive, toExclusive);
    }

    private BigDecimal roundedAverage(BigDecimal average) {
        return (average == null ? BigDecimal.ZERO : average).setScale(2, RoundingMode.HALF_UP);
    }

    private List<AdminAnalyticsDailyCountResponse> reportDailySeries(DateRange range) {
        Map<LocalDate, Long> countsByDate = adminAnalyticsRepository
                .reportsCreatedDaily(range.fromInclusive(), range.toExclusive())
                .stream()
                .collect(Collectors.toMap(AdminAnalyticsRepository.DailyCountRow::date, AdminAnalyticsRepository.DailyCountRow::count));

        return Stream.iterate(range.from(), date -> !date.isAfter(range.to()), date -> date.plusDays(1))
                .map(date -> new AdminAnalyticsDailyCountResponse(date, countsByDate.getOrDefault(date, 0L)))
                .toList();
    }

    private record DateRange(LocalDate from, LocalDate to, Instant fromInclusive, Instant toExclusive) {
    }
}
