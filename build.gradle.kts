plugins {
    java
    id("org.springframework.boot") version "3.2.2" apply false
    id("io.spring.dependency-management") version "1.1.4" apply false
}

allprojects {
    group = "com.urlshortener"
    version = "1.0.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "java")

    java {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all"))
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
        }
    }
}

// Version catalog
extra["springCloudVersion"] = "2023.0.0"
extra["caffeineVersion"] = "3.1.8"
extra["lettuceVersion"] = "6.3.1.RELEASE"
extra["cassandraDriverVersion"] = "4.17.0"
extra["kafkaVersion"] = "3.6.1"
extra["clickhouseVersion"] = "0.6.0"
extra["openTelemetryVersion"] = "1.34.1"
extra["micrometerVersion"] = "1.12.2"
