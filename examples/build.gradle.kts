plugins {
    id("configurate.java-conventions")
    application
}

dependencies {
    implementation(projects.core)
    implementation(projects.format.hocon)
    implementation(projects.format.yaml)
}

application {
    mainClass = "org.spongepowered.configurate.examples.ValueReferences"
}

tasks.withType<Javadoc>().configureEach {
    val docletOptions = options
    if (docletOptions is CoreJavadocOptions) {
        docletOptions.addBooleanOption("Xdoclint:-missing", true)
    }
}

tasks.named("copyJavadoc") {
    enabled = false
}
