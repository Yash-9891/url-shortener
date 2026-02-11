-- ClickHouse Schema for Analytics
-- Optimized for fast aggregations on large datasets

-- Create database
CREATE DATABASE IF NOT EXISTS urlshortener;

USE urlshortener;

-- Click events table with columnar storage
CREATE TABLE IF NOT EXISTS click_events (
    event_id UUID,
    short_code LowCardinality(String),
    user_id Nullable(UUID),
    clicked_at DateTime64(3),
    
    -- Geo data
    country_code LowCardinality(String) DEFAULT '',
    region LowCardinality(String) DEFAULT '',
    city String DEFAULT '',
    latitude Nullable(Float64),
    longitude Nullable(Float64),
    
    -- Device data
    device_type LowCardinality(String) DEFAULT 'unknown',
    os LowCardinality(String) DEFAULT 'unknown',
    browser LowCardinality(String) DEFAULT 'unknown',
    is_bot UInt8 DEFAULT 0,
    
    -- Referrer
    referrer_domain LowCardinality(String) DEFAULT '',
    referrer_url String DEFAULT '',
    
    -- Request metadata
    ip_hash String DEFAULT '',
    user_agent String DEFAULT '',
    
    -- Intelligence flags
    fraud_score Float32 DEFAULT 0,
    is_suspicious UInt8 DEFAULT 0
)
ENGINE = MergeTree()
PARTITION BY toYYYYMM(clicked_at)
ORDER BY (short_code, clicked_at)
TTL clicked_at + INTERVAL 2 YEAR
SETTINGS index_granularity = 8192;

-- Materialized view for hourly stats (pre-aggregated)
CREATE MATERIALIZED VIEW IF NOT EXISTS click_stats_hourly
ENGINE = SummingMergeTree()
PARTITION BY toYYYYMM(hour)
ORDER BY (short_code, hour, country_code, device_type)
AS SELECT
    short_code,
    toStartOfHour(clicked_at) AS hour,
    country_code,
    device_type,
    count() AS click_count,
    uniqExact(ip_hash) AS unique_visitors,
    sum(is_bot) AS bot_count,
    avg(fraud_score) AS avg_fraud_score
FROM click_events
GROUP BY short_code, hour, country_code, device_type;

-- Materialized view for daily stats
CREATE MATERIALIZED VIEW IF NOT EXISTS click_stats_daily
ENGINE = SummingMergeTree()
PARTITION BY toYYYYMM(day)
ORDER BY (short_code, day)
AS SELECT
    short_code,
    toStartOfDay(clicked_at) AS day,
    count() AS click_count,
    uniqExact(ip_hash) AS unique_visitors,
    sum(is_bot) AS bot_count
FROM click_events
GROUP BY short_code, day;

-- Top referrers view
CREATE MATERIALIZED VIEW IF NOT EXISTS top_referrers
ENGINE = SummingMergeTree()
PARTITION BY toYYYYMM(day)
ORDER BY (short_code, day, referrer_domain)
AS SELECT
    short_code,
    toStartOfDay(clicked_at) AS day,
    referrer_domain,
    count() AS referral_count
FROM click_events
WHERE referrer_domain != ''
GROUP BY short_code, day, referrer_domain;

-- Create indices for common queries
ALTER TABLE click_events ADD INDEX idx_country country_code TYPE bloom_filter GRANULARITY 1;
ALTER TABLE click_events ADD INDEX idx_device device_type TYPE bloom_filter GRANULARITY 1;
