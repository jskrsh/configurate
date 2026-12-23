import org.spongepowered.configurate.build.SignJarTask

plugins {
    id("org.spongepowered.configurate.build.component")
    id("com.gradleup.shadow")
}

val shaded = configurations.dependencyScope("shaded")
val shadedClasspath = configurations.resolvable("shadedClasspath") {
    extendsFrom(shaded.get())
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named<Usage>(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named<Category>(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named<LibraryElements>(LibraryElements.JAR))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named<Bundling>(Bundling.EXTERNAL))
    }
}

configurations.compileClasspath { extendsFrom(shaded.get()) }
configurations.runtimeClasspath { extendsFrom(shaded.get()) }
configurations.testImplementation { extendsFrom(shaded.get()) }

tasks.shadowJar {
    dependsOn(":core:jar") // why?
    configurations = setOf(shadedClasspath.get())
    minimize()
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

tasks.named("pmdMain") {
    enabled = false
}

if (providers.gradleProperty("spongeKeyStore").isPresent) {
    // Just update the input of the sign jar task
    tasks.shadowJar {
        dependsOn(":core:signJar") // why?
        archiveClassifier = "unsigned-all"
    }
    tasks.jar {
        archiveClassifier = "unsigned"
    }

    tasks.named<SignJarTask>("signJar") {
        dependsOn(tasks.shadowJar)

        from(zipTree(tasks.shadowJar.flatMap { it.archiveFile }))
    }
} else {
    // Replace the default artifact
    // We have to replace the default artifact which is a bit ugly
    // https://github.com/gradle/gradle/pull/13650 should make it easier
    val relevantOutgoings = listOf(
        JavaPlugin.API_ELEMENTS_CONFIGURATION_NAME,
        JavaPlugin.RUNTIME_ELEMENTS_CONFIGURATION_NAME,
    )

    relevantOutgoings.forEach { configurationName ->
        configurations.named(configurationName) {
            outgoing.artifact(tasks.shadowJar)
        }
    }

    tasks.shadowJar {
        archiveClassifier = ""
    }
    tasks.jar {
        archiveClassifier = "thin"
    }

    afterEvaluate {
        relevantOutgoings.forEach { configurationName ->
            configurations.named(configurationName) {
                outgoing.artifacts.removeIf { it.classifier == "thin" }
            }
        }
    }
}
