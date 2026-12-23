plugins {
    id("org.spongepowered.configurate.build.component")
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

tasks.withType<AbstractPublishToMaven>().configureEach {
    onlyIf { false } // don't publish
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
