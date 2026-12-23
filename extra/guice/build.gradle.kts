plugins {
    id("org.spongepowered.configurate.build.component")
}

description = "Guice support for Configurate's object mapper"

dependencies {
    implementation(projects.core)
    implementation(libs.guice)
}
