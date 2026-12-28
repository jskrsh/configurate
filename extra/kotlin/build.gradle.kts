plugins {
    id("configurate.kotlin-conventions")
}

description = "Kotlin API support for Configurate"

dependencies {
    api(projects.core)
    api(libs.kotlin.coroutines)
    implementation(libs.kotlin.reflect)

    testImplementation(projects.format.yaml)
}

kotlin {
    compilerOptions {
        optIn.add("kotlin.RequiresOptIn")
        freeCompilerArgs.add("-Xemit-jvm-type-annotations")
    }
}

val kotlinClasses = sourceSets.main.flatMap { it.kotlin.destinationDirectory }
val kotlinModule = "$group.extra.kotlin"
tasks.compileJava {
    options.compilerArgumentProviders.add(
        CommandLineArgumentProvider {
            listOf("--patch-module", "$kotlinModule=${kotlinClasses.get().asFile}")
        }
    )
}
