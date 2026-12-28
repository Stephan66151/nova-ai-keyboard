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

rootProject.name = "NovaAIKeyboard"

include(":app")
include(":keyboard")
include(":designsystem")
include(":data")
include(":ai")
include(":translation")
include(":emoji")
include(":voice")
