import com.diffplug.gradle.spotless.FormatExtension
import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    id("com.diffplug.spotless")
}

val libs = the<LibrariesForLibs>()
val rootDirectory = isolated.rootProject.projectDirectory

// Apply a license header
val lineSeparator: String = System.lineSeparator()
val licenseText = rootDirectory.file("LICENSE_HEADER").asFile
    .readLines(Charsets.UTF_8)
    .joinToString(lineSeparator, prefix = "/*$lineSeparator", postfix = "$lineSeparator */") { " * $it".trimEnd() }

fun FormatExtension.applyCommon() {
    toggleOffOn("@formatter:off", "@formatter:on")
    leadingTabsToSpaces()
    endWithNewline()
    trimTrailingWhitespace()
}

spotless {
    java {
        licenseHeader(licenseText)
        targetExclude("generated/**", "src/main/java/generated/**")
        importOrderFile(rootDirectory.file(".spotless/configurate.importorder"))
        applyCommon()
    }
    kotlinGradle {
        applyCommon()
    }
}

plugins.withId("org.jetbrains.kotlin.jvm") {
    spotless {
        kotlin {
            targetExclude("generated/**")
            licenseHeader(licenseText)
            ktfmt(libs.versions.ktfmt.get()).kotlinlangStyle()
            applyCommon()
        }
    }
}
