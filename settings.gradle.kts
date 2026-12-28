pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        maven("https://libraries.minecraft.net")
        maven("https://repo.jskrsh.com/releases")
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "configurate"

// core
listOf("core", "tool", "bom").forEach { include(":$it") }

// formats
listOf("gson", "hocon", "jackson", "properties", "toml", "xml", "yaml").forEach { include(":format:$it") }

// extras
listOf("kotlin", "guice", "dfu2", "dfu3", "dfu4", "dfu7").forEach {
    include(":extra:$it")
    project(":extra:$it").name = "extra-$it"
}

includeBuild("vendor")
