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

// MVP module scope is fixed by ADR-006 — exactly these five, plus :benchmark from Phase 5.
rootProject.name = "MobileOptimizationDaemon"
include(":app")
include(":core:model")
include(":core:domain")
include(":data:local")
include(":data:android")
