-- Cassandra Schema for URL Shortener
-- Execute this in Cassandra/Amazon Keyspaces

-- Create keyspace
CREATE KEYSPACE IF NOT EXISTS urlshortener
WITH replication = {
    'class': 'SimpleStrategy',
    'replication_factor': 1
};

USE urlshortener;

-- Primary URL lookup table
-- Partition key: short_code for O(1) lookups
CREATE TABLE IF NOT EXISTS urls (
    short_code text,
    original_url text,
    user_id text,
    created_at timestamp,
    expires_at timestamp,
    is_active boolean,
    is_custom_alias boolean,
    branded_domain text,
    geo_targets map<text, text>,
    device_targets map<text, text>,
    metadata map<text, text>,
    password_hash text,
    PRIMARY KEY (short_code)
) WITH compaction = {'class': 'LeveledCompactionStrategy'}
  AND gc_grace_seconds = 864000
  AND default_time_to_live = 31536000
  AND comment = 'Primary URL lookup table';

-- URLs by user for dashboard queries
CREATE TABLE IF NOT EXISTS urls_by_user (
    user_id text,
    created_at timestamp,
    short_code text,
    original_url text,
    click_count counter,
    PRIMARY KEY (user_id, created_at, short_code)
) WITH CLUSTERING ORDER BY (created_at DESC, short_code ASC)
  AND comment = 'User URLs for dashboard';

-- URLs by branded domain
CREATE TABLE IF NOT EXISTS urls_by_domain (
    branded_domain text,
    short_code text,
    original_url text,
    created_at timestamp,
    PRIMARY KEY (branded_domain, short_code)
) WITH comment = 'Branded domain URL lookup';

-- Create indexes for common queries
CREATE INDEX IF NOT EXISTS idx_urls_user_id ON urls (user_id);
CREATE INDEX IF NOT EXISTS idx_urls_branded_domain ON urls (branded_domain);
