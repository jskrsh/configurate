plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "XML format loader for Configurate"

dependencies {
    api(projects.core)
    testImplementation(libs.guava)
}
