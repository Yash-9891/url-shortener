package com.urlshortener.analyticsservice.repository;

import com.urlshortener.common.event.UrlClickedEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;

/**
 * Repository for storing click events in ClickHouse.
 * Uses batch inserts for optimal performance.
 */
@Repository
public class ClickEventRepository {
    
    private static final Logger log = LoggerFactory.getLogger(ClickEventRepository.class);
    
    private static final String INSERT_SQL = """
        INSERT INTO click_events (
            event_id, short_code, clicked_at,
            country_code, region, city, latitude, longitude,
            device_type, os, browser, is_bot,
            referrer_domain, referrer_url,
            ip_hash, user_agent,
            fraud_score, is_suspicious
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
    
    private final DataSource clickHouseDataSource;
    
    public ClickEventRepository(@Qualifier("clickHouseDataSource") DataSource clickHouseDataSource) {
        this.clickHouseDataSource = clickHouseDataSource;
    }
    
    /**
     * Batch insert click events into ClickHouse.
     */
    public void batchInsert(List<UrlClickedEvent> events) {
        if (events.isEmpty()) return;
        
        try (Connection conn = clickHouseDataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_SQL)) {
            
            for (UrlClickedEvent event : events) {
                int i = 1;
                stmt.setString(i++, event.eventId().toString());
                stmt.setString(i++, event.shortCode() != null ? event.shortCode() : "");
                stmt.setTimestamp(i++, Timestamp.from(event.timestamp()));
                stmt.setString(i++, event.countryCode() != null ? event.countryCode() : "");
                stmt.setString(i++, event.region() != null ? event.region() : "");
                stmt.setString(i++, event.city() != null ? event.city() : "");
                stmt.setObject(i++, event.latitude());
                stmt.setObject(i++, event.longitude());
                stmt.setString(i++, event.deviceType() != null ? event.deviceType() : "unknown");
                stmt.setString(i++, event.os() != null ? event.os() : "unknown");
                stmt.setString(i++, event.browser() != null ? event.browser() : "unknown");
                stmt.setBoolean(i++, event.isBot());
                stmt.setString(i++, event.referrerDomain() != null ? event.referrerDomain() : "");
                stmt.setString(i++, event.referrerUrl() != null ? event.referrerUrl() : "");
                stmt.setString(i++, event.ipHash() != null ? event.ipHash() : "");
                stmt.setString(i++, event.userAgent() != null ? event.userAgent() : "");
                stmt.setFloat(i++, event.fraudScore() != null ? event.fraudScore() : 0f);
                stmt.setBoolean(i++, event.isSuspicious());
                
                stmt.addBatch();
            }
            
            int[] results = stmt.executeBatch();
            log.debug("Inserted {} click events into ClickHouse", results.length);
            
        } catch (Exception e) {
            log.error("Failed to batch insert click events", e);
            throw new RuntimeException("ClickHouse insert failed", e);
        }
    }
}
