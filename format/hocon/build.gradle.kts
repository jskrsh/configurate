plugins {
    id("configurate.shadow-conventions")
}

description = "HOCON format loader for Configurate"

dependencies {
    api(projects.core)
    shaded("configurate.thirdparty:typesafe-config:version-from-submodule") {
        isTransitive = false
    }
    testImplementation(libs.guava)
}

tasks.shadowJar {
    relocate("com.typesafe.config", "${project.group}.hocon.internal.typesafeconfig")
}
