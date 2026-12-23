pluginManagement {
    repositories {
        maven("https://repo.stellardrift.ca/maven/internal/") {
            name = "stellardriftReleases"
            mavenContent { releasesOnly() }
        }
        maven("https://repo.papermc.io/repository/maven-snapshots/") {
            name = "papermcSnapshots"
            mavenContent { snapshotsOnly() }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        pluginManagement.repositories.forEach { add(it) }
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml")) // include from parent project
        }
    }
}

rootProject.name = "configurate-build-logic"
