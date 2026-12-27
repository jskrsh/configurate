import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.getSupportedKotlinVersion
import org.jetbrains.dokka.gradle.tasks.DokkaGeneratePublicationTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin)
    alias(libs.plugins.dokka)
    alias(libs.plugins.dokka.javadoc)
    alias(libs.plugins.detekt)
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "Kotlin API support for Configurate"

sourceSets.create("examples") {
    compileClasspath += sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
}

dependencies {
    "examplesImplementation"(sourceSets.main.map { it.output })
    "examplesImplementation"(projects.format.yaml)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
        optIn.add("kotlin.RequiresOptIn")
        freeCompilerArgs.add("-Xemit-jvm-type-annotations")
    }
}

val dokkaJavadoc = tasks.named<DokkaGeneratePublicationTask>("dokkaGeneratePublicationJavadoc")
tasks.named<Jar>("javadocJar") {
    from(dokkaJavadoc.flatMap { it.outputDirectory })
}

tasks.javadoc {
    enabled = false
}

val dokkaModuleName = "configurate-${project.name}"
val examplesSources = kotlin.sourceSets.named("examples").map { it.kotlin.sourceDirectories }
dokka {
    moduleName = dokkaModuleName
    dokkaSourceSets.configureEach {
        includes.from(layout.projectDirectory.file("src/main/packages.md"))
        samples.from(examplesSources)
        jdkVersion = 21
        reportUndocumented = true
    }
}

tasks.withType<Detekt>().configureEach {
    config.setFrom(isolated.rootProject.projectDirectory.file(".detekt/detekt.yml"))
    jvmTarget = "21"
}

configurations.named("detekt") {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion(getSupportedKotlinVersion())
        }
    }
}

dependencies {
    api(projects.core)
    implementation(libs.kotlin.reflect)
    // This version has to be kept in sync with the Kotlin plugin version
    api(libs.kotlin.coroutines)
}

val kotlinClasses = sourceSets.main.flatMap { it.kotlin.destinationDirectory }
tasks.compileJava {
    options.compilerArgumentProviders.add(
        CommandLineArgumentProvider {
            listOf("--patch-module", "${project.group}.extra.kotlin=${kotlinClasses.get().asFile}")
        }
    )
}
