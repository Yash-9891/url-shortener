pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "url-shortener"

// Core services
include("services:url-service")
include("services:redirect-service")
include("services:analytics-service")

// Shared libraries
include("libs:common")
include("libs:security")
