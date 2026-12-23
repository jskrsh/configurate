plugins {
    id("configurate.shadow-conventions")
}

description = "TOML format loader for Configurate"

dependencies {
    api(projects.core)
    shaded(libs.tomlj)
}

tasks.shadowJar {
    relocate("org.tomlj", "${project.group}.toml.internal.tomlj")
}
