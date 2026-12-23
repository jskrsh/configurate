plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "JSON format loader for Configurate, implemented using Jackson"

dependencies {
    api(projects.core)
    api(libs.jackson)
    testImplementation(libs.guava)
}
