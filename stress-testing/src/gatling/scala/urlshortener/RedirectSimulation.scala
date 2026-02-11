package urlshortener

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

/**
 * Gatling simulation for redirect endpoint (hot path).
 * Target: 10,000 RPS sustained for 10 minutes
 * 
 * This is the most critical performance test as redirects are the hot path.
 * 
 * Run with: ./gradlew :stress-testing:gatlingRun-urlshortener.RedirectSimulation
 */
class RedirectSimulation extends Simulation {

  // HTTP configuration for redirect service
  val httpProtocol = http
    .baseUrl("http://localhost:8081")
    .acceptHeader("*/*")
    .userAgentHeader("Gatling/StressTest")
    .disableFollowRedirect  // Don't follow redirects, just measure response time

  // Pre-defined short codes to test (should exist in DB)
  // In real test, seed database first or use feeder from file
  val shortCodeFeeder = Iterator.continually(Map(
    "shortCode" -> s"test${scala.util.Random.nextInt(10000)}"
  ))

  // Cache hit scenario - repeatedly hit same codes
  val cacheHitCodes = Array("popular1", "popular2", "popular3", "popular4", "popular5")
  val cacheHitFeeder = Iterator.continually(Map(
    "shortCode" -> cacheHitCodes(scala.util.Random.nextInt(cacheHitCodes.length))
  ))

  // Scenario: Random redirects (cache miss heavy)
  val redirectScenario = scenario("Redirect (Random)")
    .feed(shortCodeFeeder)
    .exec(
      http("Redirect ${shortCode}")
        .get("/${shortCode}")
        .check(status.in(200, 301, 302, 404))
    )

  // Scenario: Popular URLs (cache hit heavy)
  val popularRedirectScenario = scenario("Redirect (Popular)")
    .feed(cacheHitFeeder)
    .exec(
      http("Redirect Popular ${shortCode}")
        .get("/${shortCode}")
        .check(status.in(200, 301, 302, 404))
    )

  // Load profile: Target 10,000 RPS
  // 80% cache hits, 20% random (simulates real traffic pattern)
  setUp(
    // Popular URLs - cache hits (80% of traffic)
    popularRedirectScenario.inject(
      // Warm up cache
      rampUsersPerSec(10).to(1000).during(1.minute),
      // Ramp to target (8000 RPS)
      rampUsersPerSec(1000).to(8000).during(2.minutes),
      // Sustain at target
      constantUsersPerSec(8000).during(10.minutes),
      // Cool down
      rampUsersPerSec(8000).to(100).during(30.seconds)
    ),
    // Random URLs - cache misses (20% of traffic)
    redirectScenario.inject(
      rampUsersPerSec(10).to(500).during(1.minute),
      rampUsersPerSec(500).to(2000).during(2.minutes),
      constantUsersPerSec(2000).during(10.minutes),
      rampUsersPerSec(2000).to(100).during(30.seconds)
    )
  ).protocols(httpProtocol)
   .assertions(
     // Strict latency requirements for redirects
     global.responseTime.percentile(99).lt(50),     // p99 < 50ms
     global.responseTime.percentile(95).lt(20),     // p95 < 20ms
     global.responseTime.percentile(50).lt(10),     // median < 10ms
     global.successfulRequests.percent.gt(99),      // > 99% success (includes 404)
     global.requestsPerSec.gt(8000)                 // > 8000 RPS achieved
   )
}
