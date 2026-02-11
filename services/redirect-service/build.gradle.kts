plugins {
    java
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

dependencies {
    // Project modules
    implementation(project(":libs:common"))
    implementation(project(":libs:security"))
    
    // Spring Boot WebFlux (Reactive)
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-redis-reactive")
    
    // Cassandra reactive
    implementation("org.springframework.boot:spring-boot-starter-data-cassandra-reactive")
    
    // Kafka (fire-and-forget for analytics)
    implementation("org.springframework.kafka:spring-kafka")
    implementation("io.projectreactor.kafka:reactor-kafka")
    
    // Caching
    implementation("com.github.ben-manes.caffeine:caffeine:3.1.8")
    
    // Observability
    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation("io.opentelemetry:opentelemetry-api:1.34.1")
    
    // User agent parsing
    implementation("com.github.ua-parser:uap-java:1.6.1")
    
    // Utilities
    implementation("org.apache.commons:commons-lang3:3.14.0")
    
    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("io.projectreactor:reactor-test")
}

tasks.bootJar {
    archiveFileName.set("redirect-service.jar")
}
