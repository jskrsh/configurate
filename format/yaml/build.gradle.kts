plugins {
    id("configurate.shadow-conventions")
    id("configurate.publishing-conventions")
}

description = "YAML format loader for Configurate"

dependencies {
    api(projects.core)
    shaded("configurate.thirdparty:snakeyaml:version-from-submodule")
}

tasks.shadowJar {
    relocate("org.yaml.snakeyaml", "${project.group}.yaml.internal.snakeyaml")
}
