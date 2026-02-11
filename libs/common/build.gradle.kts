plugins {
    `java-library`
}

dependencies {
    // Jackson for JSON
    api("com.fasterxml.jackson.core:jackson-databind:2.16.1")
    api("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.16.1")
    
    // Validation
    api("jakarta.validation:jakarta.validation-api:3.0.2")
    
    // Logging
    api("org.slf4j:slf4j-api:2.0.11")
    
    // OpenTelemetry
    api("io.opentelemetry:opentelemetry-api:1.34.1")
    
    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testImplementation("org.assertj:assertj-core:3.25.1")
    testImplementation("org.mockito:mockito-core:5.8.0")
}
