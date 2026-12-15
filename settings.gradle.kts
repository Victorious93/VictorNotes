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

rootProject.name = "VictorNotes"

// Notes engine reused from Victorious93/VictorFiles (see notes-core/PROVENANCE.md).
include(":notes-core")
// VictorNotes pure-JVM logic: tasks, reminders, stores.
include(":core")
// Android app (Jetpack Compose).
include(":app")
