plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "Integration between Configurate and Mojang's DataFixerUpper v2 library"

dependencies {
    api(projects.core)
    api(libs.dfu.v2)
    testImplementation(projects.format.gson)
}

tasks.withType<Javadoc>().configureEach {
    val docletOptions = options
    if (docletOptions is StandardJavadocDocletOptions) {
        docletOptions.links("https://kvverti.github.io/Documented-DataFixerUpper/snapshot/")
    }
}
