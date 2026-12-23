plugins {
    id("configurate.java-conventions")
}

description = "Guice support for Configurate's object mapper"

dependencies {
    implementation(projects.core)
    implementation(libs.guice)
}
