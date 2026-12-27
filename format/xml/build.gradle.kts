plugins {
    id("configurate.java-conventions")
}

description = "XML format loader for Configurate"

dependencies {
    api(projects.core)
    testImplementation(libs.guava)
}
