pluginManagement {
    repositories {
        google()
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

rootProject.name = "PastaFPS"

include(":app")
include(":core:common")
include(":core:model")
include(":core:data")
include(":core:designsystem")
include(":feature:gamingspace")
include(":feature:gameturbo")
include(":feature:shizuku")
