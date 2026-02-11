# 🚀 Free-Tier Deployment Guide — Step by Step

> All code changes are done. Follow these exact steps to deploy.

---

## Step 1: Neon (PostgreSQL) — 2 minutes

1. Open [console.neon.tech](https://console.neon.tech)
2. Click **"New Project"**
3. **Project name:** `urlshortener`
4. **Region:** closest to you
5. Click **Create Project**
6. **Copy the connection string** — save it somewhere (looks like `postgresql://neondb_owner:xxx@xxx.neon.tech/neondb`)
7. Go to **SQL Editor** → paste this entire file and run it:

```
File: infrastructure/database/postgresql-schema.sql
```

> 📝 Save these values:
> - `POSTGRES_URL` = `jdbc:postgresql://YOUR_HOST/neondb?sslmode=require`
> - `POSTGRES_USER` = from connection string
> - `POSTGRES_PASSWORD` = from connection string

---

## Step 2: Upstash Redis — 1 minute

1. Open [console.upstash.com](https://console.upstash.com)
2. Click **Create Database**
3. **Name:** `urlshortener-cache`
4. **Region:** same as Neon
5. **TLS:** Enable

> 📝 Save these:
> - `REDIS_HOST` = endpoint (e.g., `xxx.upstash.io`)
> - `REDIS_PORT` = `6379`
> - `REDIS_PASSWORD` = from dashboard

---

## Step 3: Upstash Kafka — 2 minutes

1. In Upstash → **Kafka** tab → **Create Cluster**
2. **Name:** `urlshortener-events`
3. **Region:** same as above
4. After creation → **Topics** tab:
   - Create topic: `click-events`
   - Create topic: `url-events`

> 📝 Save these:
> - `KAFKA_BOOTSTRAP_SERVERS` = endpoint from dashboard

---

## Step 4: DataStax Astra (Cassandra) — 3 minutes

1. Open [astra.datastax.com](https://astra.datastax.com)
2. Click **Create Database** (Serverless)
3. **Database name:** `urlshortener`
4. **Keyspace name:** `urlshortener`
5. **Region:** closest to you
6. Wait for it to become Active
7. Go to **CQL Console** → paste and run:

```
File: infrastructure/database/cassandra-schema.cql
(skip the CREATE KEYSPACE and USE commands — Astra manages those)
```

> 📝 Save these:
> - `CASSANDRA_CONTACT_POINTS` = from Astra's connect tab
> - `CASSANDRA_PORT` = `29042` (Astra uses this)
> - `CASSANDRA_DATACENTER` = from Astra dashboard

---

## Step 5: ClickHouse Cloud — 2 minutes

1. Open [clickhouse.cloud](https://clickhouse.cloud)
2. **Launch Service** (free trial)
3. **Region:** closest
4. Copy the **connection URL** (HTTPS endpoint)
5. In **SQL Console** → paste and run:

```
File: infrastructure/database/clickhouse-schema.sql
```

> 📝 Save:
> - `CLICKHOUSE_URL` = `jdbc:clickhouse://YOUR_HOST:8443/urlshortener?ssl=true`

---

## Step 6: Deploy Backend to Render — 5 minutes

1. Open [dashboard.render.com](https://dashboard.render.com)
2. Click **New** → **Blueprint**
3. Connect your `Yash-9891/url-shortener` repo
4. Render detects `render.yaml` → shows 3 services
5. Fill in env vars for each service using values from Steps 1-5:

### url-service env vars:
```
POSTGRES_URL      = jdbc:postgresql://YOUR_NEON_HOST/neondb?sslmode=require
POSTGRES_USER     = your_neon_user
POSTGRES_PASSWORD = your_neon_password
CASSANDRA_CONTACT_POINTS = your_astra_host
CASSANDRA_PORT    = 29042
CASSANDRA_KEYSPACE = urlshortener
CASSANDRA_DATACENTER = your_astra_dc
REDIS_HOST        = your_upstash_redis_host
REDIS_PORT        = 6379
KAFKA_BOOTSTRAP_SERVERS = your_upstash_kafka_endpoint
ALLOWED_ORIGINS   = https://your-vercel-app.vercel.app  (fill after Step 7)
BASE_URL          = https://redirect-service-xxxx.onrender.com
```

### redirect-service env vars:
```
CASSANDRA_CONTACT_POINTS = (same as above)
CASSANDRA_PORT    = 29042
CASSANDRA_KEYSPACE = urlshortener
CASSANDRA_DATACENTER = (same)
REDIS_HOST        = (same)
REDIS_PORT        = 6379
KAFKA_BOOTSTRAP_SERVERS = (same)
```

### analytics-service env vars:
```
KAFKA_BOOTSTRAP_SERVERS = (same)
CLICKHOUSE_URL    = jdbc:clickhouse://YOUR_CH_HOST:8443/urlshortener?ssl=true
```

6. Click **Apply** → wait for builds (may take 5-10 min)
7. Note down each service's rendered URL (e.g., `https://url-service-xxxx.onrender.com`)

---

## Step 7: Deploy Frontend to Vercel — 3 minutes

1. Open [vercel.com/new](https://vercel.com/new)
2. Import `Yash-9891/url-shortener`
3. **Configure project:**
   - **Root Directory:** `frontend`
   - **Framework Preset:** Vite
4. Add **Environment Variables:**

```
VITE_API_URL       = https://url-service-xxxx.onrender.com/api/v1/urls
VITE_AUTH_URL      = https://url-service-xxxx.onrender.com/api/v1/auth
VITE_API_BASE_URL  = https://url-service-xxxx.onrender.com/api/v1
VITE_REDIRECT_URL  = https://redirect-service-xxxx.onrender.com
VITE_ANALYTICS_URL = https://analytics-service-xxxx.onrender.com/api/v1/analytics
```

5. Click **Deploy**
6. Copy your Vercel URL → go back to Render → update `ALLOWED_ORIGINS` in url-service

---

## ✅ Done!

Your app should now be live at your Vercel URL. First load may be slow (~30-60s) because Render free-tier services spin down after inactivity.
