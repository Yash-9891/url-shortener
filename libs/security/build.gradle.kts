plugins {
    `java-library`
}

dependencies {
    // Project dependencies
    api(project(":libs:common"))
    
    // JWT
    api("io.jsonwebtoken:jjwt-api:0.12.3")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.3")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.3")
    
    // Spring Security (optional for consumers)
    compileOnly("org.springframework.boot:spring-boot-starter-security:3.2.2")
    compileOnly("org.springframework.boot:spring-boot-starter-web:3.2.2")
    
    // User agent parsing
    api("com.github.ua-parser:uap-java:1.6.1")
    
    // IP geolocation
    api("com.maxmind.geoip2:geoip2:4.2.0")
    
    // Hashing
    api("commons-codec:commons-codec:1.16.0")
    
    // Redis client for rate limiting
    api("redis.clients:jedis:5.1.0")
    
    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testImplementation("org.assertj:assertj-core:3.25.1")
}
