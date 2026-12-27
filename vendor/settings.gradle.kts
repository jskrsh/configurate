pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "vendor"

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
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
