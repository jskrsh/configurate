plugins {
    id("configurate.shadow-conventions")
}

description = "TOML format loader for Configurate"

dependencies {
    api(projects.core)
    shaded(libs.tomlj)
}

val readTomlj = listOf("org.tomlj", "${project.group}.toml=org.tomlj")
tasks.compileJava {
    options.compilerArgs.addAll(listOf("--add-modules", readTomlj[0], "--add-reads", readTomlj[1]))
}

tasks.shadowJar {
    relocate("org.tomlj", "${project.group}.toml.internal.tomlj")
}
