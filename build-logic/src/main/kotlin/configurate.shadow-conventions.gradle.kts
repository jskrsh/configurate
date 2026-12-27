plugins {
    id("configurate.java-conventions")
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

// The default artifact is already replaced by the shadow jar
shadow {
    addShadowVariantIntoJavaComponent = false
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

tasks.named("pmdMain") {
    enabled = false
}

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
    excludes.remove("module-info.class")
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
