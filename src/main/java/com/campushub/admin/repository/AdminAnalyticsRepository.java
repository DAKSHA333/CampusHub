package com.campushub.admin.repository;

import com.campushub.admin.dto.AdminAnalyticsGroupCountResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * SQL-backed aggregate queries for the admin analytics dashboard.
 */
@Repository
public class AdminAnalyticsRepository {

    private static final String RANGE_FILTER = "created_at >= :fromInclusive and created_at < :toExclusive";
    private static final List<String> MODERATION_ACTIONS = List.of(
            "RESOLVE_KEEP_CONTENT",
            "RESOLVE_REMOVE_CONTENT",
            "REJECT_REPORT"
    );

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AdminAnalyticsRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long count(String tableName) {
        return queryLong("select count(*) from " + tableName, Map.of());
    }

    public long countCreatedInRange(String tableName, Instant fromInclusive, Instant toExclusive) {
        return queryLong(
                "select count(*) from " + tableName + " where " + RANGE_FILTER,
                rangeParams(fromInclusive, toExclusive));
    }

    public List<AdminAnalyticsGroupCountResponse> usersByRole() {
        return groupCounts("select role as bucket, count(*) as total from users group by role order by role", Map.of());
    }

    public List<AdminAnalyticsGroupCountResponse> usersByStatus() {
        return groupCounts("""
                select case when enabled then 'ACTIVE' else 'SUSPENDED' end as bucket, count(*) as total
                from users
                group by enabled
                order by bucket
                """, Map.of());
    }

    public List<AdminAnalyticsGroupCountResponse> placementEntriesByType() {
        return groupCounts("""
                select entry_type as bucket, count(*) as total
                from placement_entries
                group by entry_type
                order by entry_type
                """, Map.of());
    }

    public List<AdminAnalyticsGroupCountResponse> reportsByStatus() {
        return groupCounts("""
                select status as bucket, count(*) as total
                from reports
                group by status
                order by status
                """, Map.of());
    }

    public long pendingReports() {
        return queryLong("select count(*) from reports where status in ('OPEN', 'IN_REVIEW')", Map.of());
    }

    public long moderationActionsInRange(Instant fromInclusive, Instant toExclusive) {
        MapSqlParameterSource params = rangeParams(fromInclusive, toExclusive)
                .addValue("actions", MODERATION_ACTIONS);
        return queryLong("""
                select count(*)
                from audit_logs
                where action in (:actions)
                  and target_type = 'REPORT'
                  and created_at >= :fromInclusive
                  and created_at < :toExclusive
                """, params);
    }

    public BigDecimal averageOverallRating() {
        BigDecimal average = jdbcTemplate.queryForObject("select avg(rating) from reviews", Map.of(), BigDecimal.class);
        return average == null ? BigDecimal.ZERO : average;
    }

    public List<DailyCountRow> reportsCreatedDaily(Instant fromInclusive, Instant toExclusive) {
        return jdbcTemplate.query("""
                select cast(created_at as date) as bucket, count(*) as total
                from reports
                where created_at >= :fromInclusive and created_at < :toExclusive
                group by cast(created_at as date)
                order by bucket
                """,
                rangeParams(fromInclusive, toExclusive),
                (rs, rowNum) -> new DailyCountRow(toLocalDate(rs.getObject("bucket")), rs.getLong("total")));
    }

    private List<AdminAnalyticsGroupCountResponse> groupCounts(String sql, Map<String, ?> params) {
        return jdbcTemplate.query(sql, params, (rs, rowNum) ->
                new AdminAnalyticsGroupCountResponse(rs.getString("bucket"), rs.getLong("total")));
    }

    private long queryLong(String sql, Map<String, ?> params) {
        Number result = jdbcTemplate.queryForObject(sql, params, Number.class);
        return result == null ? 0L : result.longValue();
    }

    private long queryLong(String sql, MapSqlParameterSource params) {
        Number result = jdbcTemplate.queryForObject(sql, params, Number.class);
        return result == null ? 0L : result.longValue();
    }

    private MapSqlParameterSource rangeParams(Instant fromInclusive, Instant toExclusive) {
        return new MapSqlParameterSource()
                .addValue("fromInclusive", fromInclusive)
                .addValue("toExclusive", toExclusive);
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate();
        }
        return LocalDate.parse(value.toString());
    }

    public record DailyCountRow(LocalDate date, long count) {
    }
}
