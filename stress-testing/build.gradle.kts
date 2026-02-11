plugins {
    id("scala")
    id("io.gatling.gradle") version "3.10.3"
}

repositories {
    mavenCentral()
}

dependencies {
    gatlingImplementation("io.gatling.highcharts:gatling-charts-highcharts:3.10.3")
    gatlingImplementation("io.gatling:gatling-core:3.10.3")
    gatlingImplementation("io.gatling:gatling-http:3.10.3")
}

gatling {
    // Gatling configuration
    logLevel = "WARN"
    
    // Simulation settings
    simulationsDir = "src/gatling/scala"
    resourcesDir = "src/gatling/resources"
    resultsDir = "build/reports/gatling"
}
