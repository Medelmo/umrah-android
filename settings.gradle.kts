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

// :app braucht das Android SDK. In Umgebungen ohne SDK (z. B. Container nur fuer :core)
// kann es mit -PskipApp=true oder -Dumrah.skipApp=true uebersprungen werden.
val skipApp = providers.gradleProperty("skipApp").isPresent || providers.systemProperty("umrah.skipApp").isPresent

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        if (!skipApp) {
            google {
                content {
                    includeGroupByRegex("com\\.android.*")
                    includeGroupByRegex("com\\.google.*")
                    includeGroupByRegex("androidx.*")
                }
            }
        }
    }
}

rootProject.name = "umrah"
include(":core")
if (!skipApp) {
    include(":app")
}
