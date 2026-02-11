# System Design: Enterprise URL Shortener

## Table of Contents
1. [System Overview](#system-overview)
2. [Architecture](#architecture)
3. [Data Flow](#data-flow)
4. [Database Design](#database-design)
5. [Scalability & Capacity Planning](#scalability--capacity-planning)
6. [Performance Optimizations](#performance-optimizations)
7. [Security](#security)

---

## System Overview

An enterprise-grade URL shortening platform designed to handle **millions of requests per day** with sub-50ms redirect latency.

### Key Metrics Targets

| Metric | Target |
|--------|--------|
| URL Creation | 1,000 RPS |
| Redirects | 10,000 RPS |
| Redirect Latency (p99) | < 50ms |
| Availability | 99.9% |
| Data Retention | 2 years |

---

## Architecture

### High-Level Architecture

```mermaid
graph TB
    subgraph "Client Layer"
        WEB[Web Frontend]
        API[API Clients]
    end

    subgraph "Edge Layer"
        CDN[CloudFront CDN]
        LB[AWS ALB / K8s Ingress]
    end

    subgraph "Application Layer"
        URL[URL Service<br/>Port 8080]
        REDIRECT[Redirect Service<br/>Port 8081]
        ANALYTICS[Analytics Service<br/>Port 8082]
    end

    subgraph "Caching Layer"
        REDIS[(Redis Cluster)]
    end

    subgraph "Data Layer"
        CASSANDRA[(Cassandra<br/>URL Mappings)]
        POSTGRES[(PostgreSQL<br/>User Data)]
        CLICKHOUSE[(ClickHouse<br/>Analytics)]
    end

    subgraph "Messaging Layer"
        KAFKA[Apache Kafka]
    end

    WEB --> CDN
    API --> LB
    CDN --> LB
    LB --> URL
    LB --> REDIRECT
    
    URL --> REDIS
    URL --> CASSANDRA
    URL --> POSTGRES
    URL --> KAFKA
    
    REDIRECT --> REDIS
    REDIRECT --> CASSANDRA
    REDIRECT --> KAFKA
    
    KAFKA --> ANALYTICS
    ANALYTICS --> CLICKHOUSE
```

### Service Responsibilities

| Service | Responsibility | Tech |
|---------|---------------|------|
| **URL Service** | CRUD operations, alias management, user auth | Spring Boot 3.2 |
| **Redirect Service** | High-performance redirects (read-heavy) | Spring WebFlux (reactive) |
| **Analytics Service** | Click event processing, aggregations | Kafka Consumer + ClickHouse |

---

## Data Flow

### URL Creation Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant U as URL Service
    participant R as Redis
    participant CA as Cassandra
    participant K as Kafka

    C->>U: POST /api/v1/urls
    U->>U: Validate URL
    U->>U: Generate/Validate Short Code
    U->>CA: INSERT url_mapping
    U->>R: SET cache (TTL: 24h)
    U->>K: Publish UrlCreatedEvent
    U->>C: 201 Created {shortUrl}
```

### Redirect Flow (Hot Path)

```mermaid
sequenceDiagram
    participant C as Client
    participant R as Redirect Service
    participant CACHE as Redis
    participant CA as Cassandra
    participant K as Kafka

    C->>R: GET /{shortCode}
    R->>CACHE: GET shortCode
    alt Cache Hit
        CACHE-->>R: URL mapping
    else Cache Miss
        R->>CA: SELECT * FROM urls
        CA-->>R: URL mapping
        R->>CACHE: SET (async)
    end
    R->>K: Publish ClickEvent (async)
    R->>C: 302 Redirect
```

**Latency Breakdown (Target):**
- Redis lookup: ~1ms
- Response: ~1ms
- Total p99: < 10ms (cache hit), < 50ms (cache miss)

---

## Database Design

### Cassandra (URL Mappings)

**Why Cassandra?**
- O(1) lookups by partition key (short_code)
- Linear horizontal scaling
- 99.99% write availability

```sql
-- Primary lookup table
CREATE TABLE urls (
    short_code text PRIMARY KEY,
    original_url text,
    user_id uuid,
    created_at timestamp,
    expires_at timestamp,
    is_active boolean,
    geo_targets map<text, text>,
    device_targets map<text, text>
);
```

### PostgreSQL (User Data)

**Why PostgreSQL?**
- ACID transactions for user operations
- Complex queries for dashboard
- Relational integrity for API keys, domains

### ClickHouse (Analytics)

**Why ClickHouse?**
- Columnar storage for time-series analytics
- 100x faster aggregations than PostgreSQL
- Efficient compression (10:1 ratio)

**Materialized Views** pre-aggregate:
- Hourly click stats by country/device
- Daily unique visitors
- Top referrers

---

## Scalability & Capacity Planning

### Traffic Estimation

| Assumption | Value |
|------------|-------|
| Daily Active URLs | 10 million |
| Read:Write Ratio | 100:1 |
| URL Creations/day | 100,000 |
| Redirects/day | 10 million |
| Peak multiplier | 3x average |

### Storage Estimation

| Data Type | Size/Record | Records/Year | Storage/Year |
|-----------|-------------|--------------|--------------|
| URL Mapping | ~500 bytes | 36.5M | ~18 GB |
| Click Events | ~200 bytes | 3.65B | ~730 GB |
| User Data | ~1 KB | 1M | ~1 GB |

### Infrastructure Sizing

```
┌─────────────────────────────────────────────────────────┐
│                    Production Setup                      │
├─────────────────────────────────────────────────────────┤
│ URL Service:        3-20 pods (HPA on CPU/Memory)       │
│ Redirect Service:   5-50 pods (HPA, CPU-intensive)      │
│ Analytics Service:  3-10 pods (Kafka partitions)        │
├─────────────────────────────────────────────────────────┤
│ Redis Cluster:      6 nodes (3 primary + 3 replica)     │
│ Cassandra:          6 nodes (RF=3, 2 DCs)               │
│ PostgreSQL:         Primary + 2 read replicas           │
│ ClickHouse:         3 nodes (ReplicatedMergeTree)       │
│ Kafka:              3 brokers, RF=3                     │
└─────────────────────────────────────────────────────────┘
```

### Horizontal Scaling Strategy

```mermaid
graph LR
    subgraph "Auto-Scaling Triggers"
        CPU[CPU > 70%]
        MEM[Memory > 80%]
        LAT[Latency p99 > 100ms]
    end
    
    subgraph "Scaling Actions"
        SCALE[HPA Scales Pods]
        CACHE[Increase Cache TTL]
        SHED[Load Shedding]
    end
    
    CPU --> SCALE
    MEM --> SCALE
    LAT --> CACHE
    LAT --> SHED
```

---

## Performance Optimizations

### 1. Caching Strategy

| Layer | TTL | Eviction |
|-------|-----|----------|
| Redis L1 | 24h | LRU |
| Local Cache | 5min | Size-based |
| CDN | 1h | Path-based |

### 2. Read Path Optimizations

- **Async Kafka Publish**: Fire-and-forget for click events
- **Connection Pooling**: HikariCP for Cassandra driver
- **Reactive I/O**: WebFlux for non-blocking redirects

### 3. Write Path Optimizations

- **Distributed ID Generation**: Snowflake-like IDs (no coordination)
- **Batch Writes**: ClickHouse async inserts (1000 events/batch)

---

## Security

### Authentication & Authorization

```
┌──────────────────────────────────────────┐
│           Security Layers                 │
├──────────────────────────────────────────┤
│ 1. JWT Tokens (access + refresh)         │
│ 2. API Key Authentication                │
│ 3. Rate Limiting (per user tier)         │
│ 4. IP-based throttling                   │
└──────────────────────────────────────────┘
```

### Rate Limits by Tier

| Tier | URLs/hour | Redirects/min |
|------|-----------|---------------|
| Free | 100 | Unlimited |
| Pro | 5,000 | Unlimited |
| Enterprise | 50,000 | Unlimited |

### Security Features

- ✅ HTTPS everywhere
- ✅ Password hashing (bcrypt)
- ✅ JWT with short expiry (15min access, 7d refresh)
- ✅ SQL injection prevention (parameterized queries)
- ✅ XSS protection (React auto-escaping)
- ✅ CORS configuration
- ✅ Audit logging

---

## Trade-offs & Decisions

| Decision | Alternative | Rationale |
|----------|-------------|-----------|
| Cassandra over DynamoDB | Lower cost at scale, no vendor lock-in |
| ClickHouse over TimescaleDB | Better compression, faster aggregations |
| Redis over Memcached | Richer data structures, persistence |
| Kafka over RabbitMQ | Higher throughput, better replay |
| 7-char codes | 8+ chars | 62^7 = 3.5 trillion combinations |
