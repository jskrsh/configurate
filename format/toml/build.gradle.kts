plugins {
    id("org.spongepowered.configurate.build.shadow-component")
}

description = "TOML format loader for Configurate"

dependencies {
    api(projects.core)
    shaded(libs.tomlj)
}

tasks.shadowJar {
    relocate("org.tomlj", "${project.group}.configurate.toml.internal.tomlj")
}
