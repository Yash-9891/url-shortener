# [DEPLOY CHANGE] Dockerfile for URL Service (Render deployment)
# Multi-stage build: build with full JDK, run with slim JRE
# To revert: delete this file (only needed for cloud deployment)

FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

# Copy Gradle wrapper and config
COPY gradlew gradlew
COPY gradle/ gradle/
COPY build.gradle.kts build.gradle.kts
COPY settings.gradle.kts settings.gradle.kts

# Copy shared libraries
COPY libs/ libs/

# Copy service source
COPY services/url-service/ services/url-service/

# Build the service (skip tests for faster builds)
RUN chmod +x gradlew && ./gradlew :services:url-service:bootJar -x test --no-daemon

# --- Runtime stage ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/services/url-service/build/libs/url-service.jar app.jar

# Render sets PORT env var automatically
EXPOSE 8080

ENTRYPOINT ["java", "-Xmx512m", "-Xms256m", "-jar", "app.jar"]
