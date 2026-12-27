import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("configurate.java-conventions")
    id("dev.detekt")
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

val detektConfig = isolated.rootProject.projectDirectory.file(".detekt/detekt.yml")
tasks.withType<Detekt>().configureEach {
    config.setFrom(detektConfig)
    jvmTarget = "21"
}
