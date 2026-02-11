# [DEPLOY CHANGE] Dockerfile for Redirect Service (Render deployment)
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
COPY services/redirect-service/ services/redirect-service/

# Build the service (skip tests for faster builds)
RUN chmod +x gradlew && ./gradlew :services:redirect-service:bootJar -x test --no-daemon

# --- Runtime stage ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/services/redirect-service/build/libs/redirect-service.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-Xmx512m", "-Xms256m", "-jar", "app.jar"]
