plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "Integration between Configurate and Mojang's DataFixerUpper v7 library"

dependencies {
    api(projects.core)
    api(libs.dfu.v7)
    compileOnly(libs.slf4j.v2)
    testImplementation(projects.format.gson)
    testImplementation(libs.math)
}
