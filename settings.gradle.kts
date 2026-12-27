pluginManagement {
    includeBuild("build-logic")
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
        maven("https://repo.jskrsh.com/releases") {
            content { includeGroup("com.jskrsh.configurate") }
        }
        // Allow checkstyle only to be resolved from mavenLocal if set to a snapshot
        if (providers.gradleProperty("checkstyleVersion").getOrElse("").endsWith("-SNAPSHOT")) {
            mavenLocal {
                content {
                    includeGroup("com.puppycrawl.tools")
                }
            }
        }
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

if (JavaVersion.current() < JavaVersion.VERSION_25) {
    throw GradleException(
        """
        Configurate requires at least Java 25 to build, but you are running ${JavaVersion.current()}.

        Your JAVA_HOME is currently: ${System.getenv("JAVA_HOME")}
        Is this correct?
        """.trimIndent()
    )
}

rootProject.name = "configurate"

// core
listOf("core", "tool", "bom", "examples").forEach { include(":$it") }

// formats
listOf("gson", "hocon", "jackson", "toml", "xml", "yaml").forEach { include(":format:$it") }

// extras
listOf("kotlin", "guice", "dfu2", "dfu3", "dfu4", "dfu7").forEach {
    include(":extra:$it")
    project(":extra:$it").name = "extra-$it"
}

includeBuild("vendor")
