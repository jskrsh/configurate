plugins {
    `kotlin-dsl`
    alias(libs.plugins.spotless)
}

dependencies {
    constraints {
        implementation(libs.build.japicmp.core) {
            because("Use a newer version than the japicmp gradle plugin provides")
        }
    }
    api(libs.build.indra.common)
    api(libs.build.indra.crossdoc)
    api(libs.build.spotless)
    api(libs.build.errorprone)
    api(libs.build.nullaway)
    api(libs.build.japicmp.plugin)
    api(libs.build.forbidden.apis)
    api(libs.build.shadow)
    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))
}

spotless {
    kotlin {
        endWithNewline()
        leadingTabsToSpaces(4)
        trimTrailingWhitespace()
        toggleOffOn("@formatter:off", "@formatter:on")
    }
    kotlinGradle {
        endWithNewline()
        leadingTabsToSpaces(4)
        trimTrailingWhitespace()
        toggleOffOn("@formatter:off", "@formatter:on")
    }
}
