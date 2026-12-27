plugins {
    id("configurate.java-conventions")
}

description = "Integration between Configurate and Mojang's DataFixerUpper v4 library"

dependencies {
    api(projects.core)
    api(libs.dfu.v4)
    compileOnly(libs.slf4j.v1)
    testImplementation(projects.format.gson)
    testImplementation(libs.math)
}
