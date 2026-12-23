plugins {
    id("configurate.java-conventions")
    id("configurate.publishing-conventions")
}

description = "Guice support for Configurate's object mapper"

dependencies {
    implementation(projects.core)
    implementation(libs.guice)
}
