package com.urlshortener.analyticsservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Timestamp;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for querying URL analytics from ClickHouse.
 */
@Service
public class AnalyticsService {
    
    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);
    
    private final DataSource clickHouseDataSource;
    
    public AnalyticsService(@Qualifier("clickHouseDataSource") DataSource clickHouseDataSource) {
        this.clickHouseDataSource = clickHouseDataSource;
    }
    
    /**
     * Get click stats for a URL.
     */
    public UrlStats getUrlStats(String shortCode, LocalDate startDate, LocalDate endDate) {
        String sql = """
            SELECT
                count() AS total_clicks,
                uniqExact(ip_hash) AS unique_visitors,
                avg(fraud_score) AS avg_fraud_score
            FROM click_events
            WHERE short_code = ?
              AND clicked_at >= ?
              AND clicked_at < ?
            """;
        
        try (Connection conn = clickHouseDataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, shortCode);
            stmt.setTimestamp(2, Timestamp.from(startDate.atStartOfDay(ZoneOffset.UTC).toInstant()));
            stmt.setTimestamp(3, Timestamp.from(endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new UrlStats(
                    shortCode,
                    rs.getLong("total_clicks"),
                    rs.getLong("unique_visitors"),
                    rs.getDouble("avg_fraud_score")
                );
            }
            
            return new UrlStats(shortCode, 0, 0, 0.0);
            
        } catch (Exception e) {
            log.error("Failed to get URL stats for {}", shortCode, e);
            return new UrlStats(shortCode, 0, 0, 0.0);
        }
    }
    
    /**
     * Get click time series for a URL.
     */
    public List<TimeSeriesPoint> getClickTimeSeries(String shortCode, LocalDate startDate, 
                                                     LocalDate endDate, String granularity) {
        String timeFunction = switch (granularity) {
            case "hour" -> "toStartOfHour(clicked_at)";
            case "day" -> "toStartOfDay(clicked_at)";
            case "week" -> "toStartOfWeek(clicked_at)";
            case "month" -> "toStartOfMonth(clicked_at)";
            default -> "toStartOfHour(clicked_at)";
        };
        
        String sql = String.format("""
            SELECT
                %s AS time_bucket,
                count() AS click_count,
                uniqExact(ip_hash) AS unique_visitors
            FROM click_events
            WHERE short_code = ?
              AND clicked_at >= ?
              AND clicked_at < ?
            GROUP BY time_bucket
            ORDER BY time_bucket
            """, timeFunction);
        
        List<TimeSeriesPoint> result = new ArrayList<>();
        
        try (Connection conn = clickHouseDataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, shortCode);
            stmt.setTimestamp(2, Timestamp.from(startDate.atStartOfDay(ZoneOffset.UTC).toInstant()));
            stmt.setTimestamp(3, Timestamp.from(endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
            
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(new TimeSeriesPoint(
                    rs.getTimestamp("time_bucket").toInstant(),
                    rs.getLong("click_count"),
                    rs.getLong("unique_visitors")
                ));
            }
            
        } catch (Exception e) {
            log.error("Failed to get time series for {}", shortCode, e);
        }
        
        return result;
    }
    
    /**
     * Get click breakdown by country.
     */
    public Map<String, Long> getClicksByCountry(String shortCode, LocalDate startDate, LocalDate endDate) {
        return getClicksByDimension(shortCode, startDate, endDate, "country_code");
    }
    
    /**
     * Get click breakdown by device type.
     */
    public Map<String, Long> getClicksByDevice(String shortCode, LocalDate startDate, LocalDate endDate) {
        return getClicksByDimension(shortCode, startDate, endDate, "device_type");
    }
    
    /**
     * Get click breakdown by browser.
     */
    public Map<String, Long> getClicksByBrowser(String shortCode, LocalDate startDate, LocalDate endDate) {
        return getClicksByDimension(shortCode, startDate, endDate, "browser");
    }
    
    private Map<String, Long> getClicksByDimension(String shortCode, LocalDate startDate, 
                                                    LocalDate endDate, String dimension) {
        String sql = String.format("""
            SELECT
                %s AS dimension,
                count() AS click_count
            FROM click_events
            WHERE short_code = ?
              AND clicked_at >= ?
              AND clicked_at < ?
            GROUP BY dimension
            ORDER BY click_count DESC
            LIMIT 50
            """, dimension);
        
        Map<String, Long> result = new HashMap<>();
        
        try (Connection conn = clickHouseDataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, shortCode);
            stmt.setTimestamp(2, Timestamp.from(startDate.atStartOfDay(ZoneOffset.UTC).toInstant()));
            stmt.setTimestamp(3, Timestamp.from(endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
            
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String dim = rs.getString("dimension");
                if (dim != null && !dim.isEmpty()) {
                    result.put(dim, rs.getLong("click_count"));
                }
            }
            
        } catch (Exception e) {
            log.error("Failed to get {} breakdown for {}", dimension, shortCode, e);
        }
        
        return result;
    }
    
    // Record types for analytics responses
    public record UrlStats(
        String shortCode,
        long totalClicks,
        long uniqueVisitors,
        double avgFraudScore
    ) {}
    
    public record TimeSeriesPoint(
        Instant timestamp,
        long clicks,
        long uniqueVisitors
    ) {}
}
