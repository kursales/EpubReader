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
    }
}

rootProject.name = "EpubReader"
include(":app")
include(":domain")
include(":data")
include(":core:resources")
include(":core:ui")
include(":feature:splash")
include(":feature:library")
include(":feature:reader")
include(":feature:toc")
include(":feature:settings")
 