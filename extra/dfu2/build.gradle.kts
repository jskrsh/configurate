plugins {
    id("configurate.java-conventions")
}

description = "Integration between Configurate and Mojang's DataFixerUpper v2 library"

dependencies {
    api(projects.core)
    api(libs.dfu.v2)
    testImplementation(projects.format.gson)
}
