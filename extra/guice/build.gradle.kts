plugins {
    id("configurate.java-conventions")
}

description = "Guice support for Configurate's object mapper"

dependencies {
    api(projects.core)
    api(libs.guice)
    testImplementation(libs.guava)
}
