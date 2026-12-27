plugins {
    id("configurate.java-conventions")
}

description = "Integration between Configurate and Mojang's DataFixerUpper v3 library"

dependencies {
    api(projects.core)
    api(libs.dfu.v3)
    testImplementation(projects.format.gson)
    testImplementation(libs.math)
}
