plugins {
    java
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

dependencies {
    // Project modules
    implementation(project(":libs:common"))
    implementation(project(":libs:security"))
    
    // Spring Boot
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.springframework.boot:spring-boot-starter-data-cassandra")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.security:spring-security-crypto:6.2.1")
    
    // PostgreSQL
    runtimeOnly("org.postgresql:postgresql:42.7.1")
    
    // Kafka
    implementation("org.springframework.kafka:spring-kafka")
    
    // Caching
    implementation("com.github.ben-manes.caffeine:caffeine:3.1.8")
    
    // Redis
    implementation("io.lettuce:lettuce-core:6.3.1.RELEASE")
    
    // Observability
    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation("io.opentelemetry:opentelemetry-api:1.34.1")
    implementation("io.opentelemetry.instrumentation:opentelemetry-spring-boot-starter:2.1.0-alpha")
    
    // Swagger/OpenAPI
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.3.0")
    
    // Utilities
    implementation("org.apache.commons:commons-lang3:3.14.0")
    implementation("commons-validator:commons-validator:1.8.0")
    
    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.testcontainers:testcontainers:1.19.3")
    testImplementation("org.testcontainers:postgresql:1.19.3")
    testImplementation("org.testcontainers:cassandra:1.19.3")
    testImplementation("org.testcontainers:kafka:1.19.3")
}

tasks.bootJar {
    archiveFileName.set("url-service.jar")
}
