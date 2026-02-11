package urlshortener

import io.gatling.core.Predef._
import io.gatling.http.Predef._
import scala.concurrent.duration._

/**
 * Gatling simulation for URL creation endpoint.
 * Target: 1,000 RPS sustained for 5 minutes
 * 
 * Run with: ./gradlew :stress-testing:gatlingRun-urlshortener.CreateUrlSimulation
 */
class CreateUrlSimulation extends Simulation {

  // HTTP configuration
  val httpProtocol = http
    .baseUrl("http://localhost:8080")
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")
    .userAgentHeader("Gatling/StressTest")

  // URL feeder - generates unique URLs
  val urlFeeder = Iterator.continually(Map(
    "originalUrl" -> s"https://example.com/page/${System.nanoTime()}/${scala.util.Random.alphanumeric.take(10).mkString}",
    "customAlias" -> s"test${System.nanoTime() % 1000000}"
  ))

  // Scenario: Create URL without custom alias
  val createUrlScenario = scenario("Create URL")
    .feed(urlFeeder)
    .exec(
      http("Create Short URL")
        .post("/api/v1/urls")
        .body(StringBody("""{"originalUrl": "${originalUrl}"}"""))
        .check(status.in(200, 201, 429))
        .check(jsonPath("$.shortCode").optional.saveAs("shortCode"))
    )
    .pause(100.milliseconds, 500.milliseconds)

  // Scenario: Create URL with custom alias
  val createWithAliasScenario = scenario("Create URL with Alias")
    .feed(urlFeeder)
    .exec(
      http("Create Short URL with Alias")
        .post("/api/v1/urls")
        .body(StringBody("""{"originalUrl": "${originalUrl}", "customAlias": "${customAlias}"}"""))
        .check(status.in(200, 201, 409, 429))
    )
    .pause(100.milliseconds, 500.milliseconds)

  // Load profile: Ramp to 1000 RPS
  setUp(
    createUrlScenario.inject(
      // Warm up
      rampUsersPerSec(1).to(100).during(30.seconds),
      // Ramp to target
      rampUsersPerSec(100).to(1000).during(2.minutes),
      // Sustain at target
      constantUsersPerSec(1000).during(5.minutes),
      // Cool down
      rampUsersPerSec(1000).to(100).during(30.seconds)
    ),
    createWithAliasScenario.inject(
      // Lower rate for alias creation (more overhead)
      rampUsersPerSec(1).to(50).during(30.seconds),
      constantUsersPerSec(50).during(5.minutes)
    )
  ).protocols(httpProtocol)
   .assertions(
     global.responseTime.percentile(99).lt(500),    // p99 < 500ms
     global.responseTime.percentile(95).lt(200),    // p95 < 200ms
     global.successfulRequests.percent.gt(95),      // > 95% success
     global.requestsPerSec.gt(800)                  // > 800 RPS achieved
   )
}
