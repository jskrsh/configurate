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
    configurations = setOf(shadedClasspath.get())
    archiveClassifier = ""
    excludes.remove("module-info.class")
    minimize()
}
tasks.jar {
    archiveClassifier = "thin"
}

shadow {
    addShadowVariantIntoJavaComponent = false
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

tasks.named("pmdMain") {
    enabled = false
}

listOf(configurations.apiElements, configurations.runtimeElements).forEach {
    it.configure {
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.shadowJar)
    }
}
