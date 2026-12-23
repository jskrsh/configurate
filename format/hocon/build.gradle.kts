plugins {
    id("configurate.shadow-conventions")
    id("configurate.publishing-conventions")
}

description = "HOCON format loader for Configurate"

dependencies {
    api(projects.core)
    shaded("configurate.thirdparty:typesafe-config:version-from-submodule") {
        // lib has no dependencies, but classpath is polluted by scala for tests...
        isTransitive = false
    }
    testImplementation(libs.guava)
}

tasks.shadowJar {
    relocate("com.typesafe.config", "${project.group}.hocon.internal.typesafeconfig")
}
