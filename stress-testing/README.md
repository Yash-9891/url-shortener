# Stress Testing Module

This module contains Gatling load tests for the URL Shortener platform.

## Target Metrics

| Endpoint | Target RPS | p99 Latency | Duration |
|----------|------------|-------------|----------|
| URL Creation | 1,000 | < 500ms | 5 min |
| Redirects | 10,000 | < 50ms | 10 min |

## Running Tests

### Prerequisites
1. Ensure all services are running
2. Seed test data (for redirect tests)

### Run All Simulations
```bash
cd stress-testing
../gradlew gatlingRun
```

### Run Specific Simulation
```bash
# URL Creation test
../gradlew gatlingRun-urlshortener.CreateUrlSimulation

# Redirect test (hot path)
../gradlew gatlingRun-urlshortener.RedirectSimulation
```

## Reports

Reports are generated in `build/reports/gatling/` with:
- Response time distributions
- Requests per second graphs
- Error analysis
- Percentile breakdowns

## Test Scenarios

### CreateUrlSimulation
- Ramps from 1 to 1000 RPS over 2.5 minutes
- Sustains 1000 RPS for 5 minutes
- Tests both regular and custom alias creation

### RedirectSimulation
- Simulates 80% cache hits, 20% cache misses
- Ramps to 10,000 RPS
- Sustains for 10 minutes
- Strict p99 < 50ms requirement
