pluginManagement {
    repositories {
        maven("https://repo.stellardrift.ca/maven/internal/") {
            name = "stellardriftReleases"
            mavenContent { releasesOnly() }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "configurate-vendor"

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

val propsFile = file("gradle.properties")
if (!propsFile.exists()) {
    propsFile.writeText(
        "# Useful when working on /vendor\n" +
            "#vendor.disableAutoPatchApply=true\n"
    )
}

include("snakeyaml")
val typesafeConfigDir = file("typesafe-config/config")
typesafeConfigDir.mkdirs()
include("typesafe-config")
project(":typesafe-config").projectDir = typesafeConfigDir
