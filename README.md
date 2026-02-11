# 🔗 URLify — Enterprise-Grade URL Shortener

> **A production-ready, internet-scale URL shortening platform engineered for 10,000+ RPS with sub-10ms cache-hit latency.**

Built with microservices, polyglot persistence, event-driven architecture, and full cloud-native infrastructure — the kind of system designed at Google, Meta, and Amazon.

---

## 📐 System Architecture

```mermaid
graph TB
    subgraph "Client Layer"
        WEB["React SPA<br/>(Vite + Tailwind)"]
        API["API Clients"]
    end

    subgraph "Edge Layer"
        CDN["CloudFront CDN"]
        LB["AWS ALB / K8s Ingress"]
    end

    subgraph "Application Layer"
        URL["<b>URL Service</b><br/>Spring Boot 3.2<br/>Port 8080"]
        REDIRECT["<b>Redirect Service</b><br/>Spring WebFlux (Reactive)<br/>Port 8081"]
        ANALYTICS["<b>Analytics Service</b><br/>Kafka Consumer<br/>Port 8082"]
    end

    subgraph "Caching Layer"
        L1["Caffeine L1<br/>(50K entries, 5min TTL)"]
        L2["Redis Cluster L2<br/>(24h TTL, LRU)"]
    end

    subgraph "Data Layer"
        CASSANDRA[("Apache Cassandra<br/>URL Mappings")]
        POSTGRES[("PostgreSQL<br/>Users, API Keys, Audit")]
        CLICKHOUSE[("ClickHouse<br/>Analytics OLAP")]
    end

    subgraph "Messaging"
        KAFKA["Apache Kafka<br/>Click Events"]
    end

    WEB --> CDN --> LB
    API --> LB
    LB --> URL
    LB --> REDIRECT

    URL --> L2 --> CASSANDRA
    URL --> POSTGRES
    URL --> KAFKA

    REDIRECT --> L1 --> L2
    L2 --> CASSANDRA
    REDIRECT --> KAFKA

    KAFKA --> ANALYTICS --> CLICKHOUSE
```

---

## 🏆 FAANG-Level Engineering Highlights

### Architecture & Design Patterns

| Pattern | Implementation | Why It Matters |
|---------|---------------|----------------|
| **Hexagonal Architecture** | URL Service uses Ports & Adapters (`CreateUrlUseCase`, `UrlRepository`, `UrlCachePort`) | Testable, swappable infrastructure — the same pattern used at Netflix |
| **3-Tier Caching** | Caffeine (L1, ~1µs) → Redis (L2, ~1ms) → Cassandra (L3, ~10ms) | Inspired by Facebook's TAO cache hierarchy |
| **Reactive Non-Blocking I/O** | Redirect Service built on Spring WebFlux + Project Reactor | Same approach as Netflix Zuul 2 for maximum throughput |
| **Event-Driven Architecture** | Async click event publishing via Kafka (fire-and-forget) | Decoupled analytics — zero impact on redirect latency |
| **Polyglot Persistence** | Cassandra (URLs) + PostgreSQL (Users) + ClickHouse (Analytics) | Right database for the right workload |
| **Distributed ID Generation** | Snowflake-like short code generation (no coordination) | Same strategy used at Twitter for tweet IDs |

### Performance Targets

| Metric | Target | Design Decision |
|--------|--------|----------------|
| **URL Creation** | 1,000 RPS | Cassandra write-optimized with LeveledCompaction |
| **Redirects** | 10,000 RPS | WebFlux + 3-tier cache, HPA scales to 50 pods |
| **Redirect Latency (p99)** | < 10ms (cache hit) | Caffeine L1 cache with 50K entries |
| **Redirect Latency (p99)** | < 50ms (cache miss) | Cassandra O(1) partition key lookup |
| **Availability** | 99.9% | Multi-AZ, graceful degradation, circuit breakers |

---

## 🧱 Microservices Breakdown

### 1. URL Service (Spring Boot 3.2) — Port 8080
The CRUD backbone with **hexagonal architecture** for clean separation of concerns.

```
url-service/
├── adapter/
│   ├── in/web/           # REST controllers (AuthController, UrlController)
│   └── out/
│       ├── cache/        # RedisUrlCache adapter
│       ├── messaging/    # KafkaEventPublisher adapter
│       └── persistence/  # CassandraUrlRepository adapter
├── application/
│   ├── port/
│   │   ├── in/           # Use cases (CreateUrlUseCase, GetUrlUseCase)
│   │   └── out/          # Port interfaces (UrlRepository, UrlCachePort)
│   └── service/          # Core business logic (UrlService, UserService)
└── infrastructure/       # Spring configuration
```

**Key endpoints:**
- `POST /api/v1/urls` — Create shortened URL (with optional custom alias)
- `GET /api/v1/urls/my` — List user's URLs
- `POST /api/v1/auth/signup` | `POST /api/v1/auth/login` — JWT authentication

### 2. Redirect Service (Spring WebFlux) — Port 8081
The **hot path** — fully reactive, non-blocking redirect engine.

```java
// 3-Tier Cache Lookup Strategy
public Mono<UrlMapping> lookup(String shortCode) {
    // L1: Caffeine in-process cache (~1µs)
    UrlMapping local = localCache.getIfPresent(shortCode);
    if (local != null) return Mono.just(local);

    // L2: Redis (~1-5ms) with graceful degradation
    return lookupFromRedis(shortCode)
        .switchIfEmpty(
            // L3: Cassandra (~5-20ms) with async cache backfill
            lookupFromCassandra(shortCode)
                .doOnNext(m -> cacheInRedis(shortCode, m))
        );
}
```

- 50,000-entry L1 cache with Caffeine
- Fire-and-forget Kafka click event publishing
- Graceful degradation: Redis failure → Cassandra fallback (no downtime)

### 3. Analytics Service — Port 8082
Real-time event processing pipeline.

- **Kafka Consumer** → processes click events (geo, device, referrer)
- **ClickHouse** materialized views for pre-aggregated analytics:
  - Hourly stats by country/device
  - Daily unique visitors (HyperLogLog via `uniqExact`)
  - Top referrers
  - Fraud detection scoring

---

## 🗄️ Database Design (Polyglot Persistence)

### Apache Cassandra — URL Mappings
**Why:** O(1) lookups by partition key, linear horizontal scaling, 99.99% write availability

```sql
CREATE TABLE urls (
    short_code text PRIMARY KEY,     -- O(1) lookup
    original_url text,
    user_id text,
    expires_at timestamp,            -- TTL support
    geo_targets map<text, text>,     -- Geo-targeted redirects
    device_targets map<text, text>,  -- Device-targeted redirects
    password_hash text               -- Password-protected links
) WITH compaction = {'class': 'LeveledCompactionStrategy'}
  AND default_time_to_live = 31536000;  -- 1 year auto-cleanup

-- Denormalized table for dashboard (Cassandra pattern)
CREATE TABLE urls_by_user (
    user_id text, created_at timestamp, short_code text,
    PRIMARY KEY (user_id, created_at, short_code)
) WITH CLUSTERING ORDER BY (created_at DESC);
```

### ClickHouse — Analytics (Columnar OLAP)
**Why:** 100x faster aggregations than PostgreSQL, 10:1 compression ratio

```sql
CREATE TABLE click_events (
    short_code LowCardinality(String),  -- Dictionary encoding
    clicked_at DateTime64(3),
    country_code LowCardinality(String),
    device_type LowCardinality(String),
    fraud_score Float32,                 -- Bot detection
    ip_hash String                       -- Privacy-preserving
) ENGINE = MergeTree()
  PARTITION BY toYYYYMM(clicked_at)      -- Monthly partitions
  ORDER BY (short_code, clicked_at)
  TTL clicked_at + INTERVAL 2 YEAR;     -- Auto data retention
```

### PostgreSQL — Users & Metadata
**Why:** ACID transactions, complex queries, relational integrity

- Users table with **tiered rate limiting** (Free: 100/hr, Pro: 5K/hr, Enterprise: 50K/hr)
- API key management with scopes and expiration
- Full audit log with JSONB metadata
- Branded domain verification with SSL tracking

---

## ☁️ Cloud Infrastructure (Terraform + Kubernetes)

### AWS Infrastructure (Terraform)

```
infrastructure/terraform/
├── main.tf              # Orchestration with S3 backend + DynamoDB locking
├── modules/
│   ├── vpc/             # Multi-AZ VPC with public/private subnets
│   ├── eks/             # EKS cluster for container orchestration
│   ├── elasticache/     # Redis cluster (6 nodes: 3 primary + 3 replica)
│   ├── keyspaces/       # Amazon Keyspaces (managed Cassandra)
│   └── msk/             # Amazon MSK (managed Kafka)
└── environments/        # Per-environment tfvars
```

### Kubernetes Manifests

**Redirect Service HPA** — scales from 6 to 50 pods:
```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
spec:
  minReplicas: 6
  maxReplicas: 50
  metrics:
  - type: Resource
    resource:
      name: cpu
      target:
        averageUtilization: 60
  - type: Pods
    pods:
      metric:
        name: http_server_requests_seconds_count  # Custom Prometheus metric
      target:
        averageValue: "1000"
  behavior:
    scaleUp:
      stabilizationWindowSeconds: 30   # Aggressive scale-up
    scaleDown:
      stabilizationWindowSeconds: 300  # Conservative scale-down
```

**Production-grade features:**
- Rolling updates with `maxUnavailable: 1, maxSurge: 3`
- Prometheus scraping annotations for observability
- Readiness/liveness probes on Spring Actuator
- Graceful shutdown with `preStop` hook
- Node affinity + tolerations for dedicated node pools
- AWS NLB with cross-zone load balancing

---

## 🔐 Security

| Layer | Implementation |
|-------|---------------|
| **Authentication** | JWT (15min access + 7d refresh tokens) |
| **Rate Limiting** | Redis sliding window, tier-based (Free/Pro/Enterprise) |
| **Password Hashing** | bcrypt |
| **API Keys** | Scoped, expirable, with usage tracking |
| **Data Privacy** | IP hashing (no raw IPs stored) |
| **Audit Trail** | Full audit log with JSONB metadata |
| **Infrastructure** | VPC isolation, private subnets, security groups |

---

## 🧪 Stress Testing (Gatling)

```bash
# URL Creation — target: 1,000 RPS
.\gradlew :stress-testing:gatlingRun-urlshortener.CreateUrlSimulation

# Redirects — target: 10,000 RPS, p99 < 50ms
.\gradlew :stress-testing:gatlingRun-urlshortener.RedirectSimulation
```

---

## 🖥️ Frontend (React + Vite + Tailwind)

- **Landing page** with URL shortener, feature cards, pricing tiers
- **Dashboard** with real-time analytics (auto-refresh, visibility API)
- **Auth flow** (login/signup) with JWT token management
- Framer Motion animations, dark theme, glassmorphism

---

## 🚀 Quick Start

```bash
# 1. Start infrastructure
docker-compose up -d

# 2. Build all services
./gradlew build

# 3. Run services (separate terminals)
./gradlew :services:url-service:bootRun
./gradlew :services:redirect-service:bootRun
./gradlew :services:analytics-service:bootRun

# 4. Run frontend
cd frontend && npm install && npm run dev
```

---

## 📊 Capacity Planning

| Data Type | Size/Record | Records/Year | Storage/Year |
|-----------|-------------|-------------|-------------|
| URL Mappings | ~500 bytes | 36.5M | ~18 GB |
| Click Events | ~200 bytes | 3.65B | ~730 GB |
| User Data | ~1 KB | 1M | ~1 GB |

### Production Topology
```
URL Service:        3–20 pods  (HPA on CPU/memory)
Redirect Service:   6–50 pods  (HPA + custom Prometheus metrics)
Analytics Service:  3–10 pods  (scaled by Kafka partitions)
Redis Cluster:      6 nodes    (3 primary + 3 replica)
Cassandra:          6 nodes    (RF=3, 2 data centers)
ClickHouse:         3 nodes    (ReplicatedMergeTree)
Kafka:              3 brokers  (RF=3)
```

---

## 📂 Project Structure

```
url-shortener/
├── services/
│   ├── url-service/           # Hexagonal architecture, Spring Boot
│   ├── redirect-service/      # Reactive WebFlux, 3-tier caching
│   └── analytics-service/     # Kafka consumer, ClickHouse writer
├── libs/
│   ├── common/                # Shared DTOs, utilities
│   └── security/              # JWT auth, Spring Security filters
├── frontend/                  # React + Vite + Tailwind CSS
├── infrastructure/
│   ├── terraform/             # AWS IaC (EKS, ElastiCache, MSK, RDS)
│   ├── kubernetes/            # K8s manifests with HPA
│   └── database/              # Schema files (Cassandra, ClickHouse, PostgreSQL)
├── stress-testing/            # Gatling load tests
├── docker-compose.yml         # Local development stack
└── docs/
    └── SYSTEM_DESIGN.md       # Comprehensive system design document
```

---

## 🧠 Key Trade-off Decisions

| Decision | Alternative Considered | Rationale |
|----------|----------------------|-----------|
| Cassandra over DynamoDB | DynamoDB | No vendor lock-in, linear scaling, lower cost at scale |
| ClickHouse over TimescaleDB | TimescaleDB | 100x faster aggregations, better compression |
| Redis over Memcached | Memcached | Richer data structures, persistence, pub/sub |
| Kafka over RabbitMQ | RabbitMQ | Higher throughput, event replay, partition-based scaling |
| WebFlux over Servlet | Spring MVC | Non-blocking I/O for 10K+ concurrent redirect connections |
| 7-char short codes | 8+ chars | 62⁷ = 3.5 trillion unique combinations (sufficient for decades) |
| Caffeine L1 cache | No L1 | Eliminates network hop for hot URLs (~1µs vs ~1ms) |

---

## 📌 Tech Stack Summary

| Layer | Technology |
|-------|-----------|
| **Backend** | Java 17, Spring Boot 3.2, Spring WebFlux |
| **Frontend** | React 18, Vite, Tailwind CSS, Framer Motion |
| **URL Storage** | Apache Cassandra 4.1 |
| **User Database** | PostgreSQL 15 |
| **Analytics DB** | ClickHouse 23.8 |
| **Caching** | Redis 7 + Caffeine (L1) |
| **Messaging** | Apache Kafka (Confluent 7.5) |
| **Infrastructure** | Terraform, Kubernetes, Docker |
| **Cloud** | AWS (EKS, ElastiCache, Keyspaces, MSK, RDS) |
| **Testing** | Gatling (load), JUnit 5 (unit) |
| **Auth** | JWT (access + refresh tokens), bcrypt |

---

<p align="center">
  <b>Built with ❤️ as a demonstration of production-grade distributed systems engineering</b>
</p>
