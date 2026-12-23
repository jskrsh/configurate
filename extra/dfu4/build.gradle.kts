plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "Integration between Configurate and Mojang's DataFixerUpper v4 library"

dependencies {
    api(projects.core)
    api(libs.dfu.v4)
    compileOnly(libs.slf4j.v1)
    testImplementation(projects.format.gson)
    testImplementation(libs.math)
}

tasks.withType<Javadoc>().configureEach {
    val docletOptions = options
    if (docletOptions is StandardJavadocDocletOptions) {
        docletOptions.links("https://kvverti.github.io/Documented-DataFixerUpper/snapshot/")
    }
}
