import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    application
    alias(libs.plugins.kotlin)
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
    alias(libs.plugins.detekt)
}

description = "CLI tool to inspect Configurate's view of files"

dependencies {
    // Configurate
    implementation(projects.format.xml)
    implementation(projects.format.yaml)
    implementation(projects.format.gson)
    implementation(projects.format.hocon)
    implementation(projects.format.toml)
    implementation(projects.extra.extraKotlin)

    // Libraries
    implementation(libs.clikt)
    implementation(libs.jansi)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

val projectVersion = version.toString()
tasks.jar {
    manifest.attributes(
        mapOf(
            "Specification-Version" to projectVersion,
            "Implementation-Version" to projectVersion,
        )
    )
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension = "tar.gz"
}

tasks.withType<Detekt>().configureEach {
    config.setFrom(isolated.rootProject.projectDirectory.file(".detekt/detekt.yml"))
    jvmTarget = "21"
}

application {
    mainClass = "org.spongepowered.configurate.tool.ToolKt"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}
