pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") } // MapLibre Android artifacts
    }
}

rootProject.name = "PulseFit"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")

// Core layers
include(":core:common")
include(":core:designsystem")
include(":core:database")
include(":core:datastore")
include(":core:health")
include(":core:network")

// Domain layer (pure Kotlin, no Android SDK types except via common helpers)
include(":domain")

// Data layer (repositories, mappers, integrations)
include(":data")

// Feature layer (one module per feature, screen-scoped view models)
include(":feature:home")
include(":feature:stats")
include(":feature:sessions")
include(":feature:profile")
include(":feature:onboarding")
