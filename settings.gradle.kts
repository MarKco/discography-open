pluginManagement {
    includeBuild("build-logic")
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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Discography"
include(":app")
include(":lib:shazam")
include(":core:catalog")
include(":core:model")
include(":core:database")
include(":core:data")
include(":core:designsystem")
include(":core:ui")
include(":core:notifications")
include(":feature:collection")
include(":feature:detail")
include(":feature:random")
include(":feature:artist")
include(":feature:widget")
include(":feature:settings")
include(":feature:listeningstats")
include(":feature:spending")
include(":feature:overview")
include(":feature:addrelease")
include(":feature:kpis")
include(":feature:paths")
include(":feature:separation")
include(":feature:quiz")
include(":shared:app")
include(":tools:importer")
include(":desktopApp")
