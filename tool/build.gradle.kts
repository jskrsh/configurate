plugins {
    application
    id("configurate.kotlin-conventions")
}

description = "CLI tool to inspect, compare and convert configuration files"

dependencies {
    // Configurate
    implementation(projects.format.xml)
    implementation(projects.format.yaml)
    implementation(projects.format.gson)
    implementation(projects.format.hocon)
    implementation(projects.format.toml)
    implementation(projects.format.properties)

    // Libraries
    implementation(libs.clikt)
    implementation(libs.java.diff.utils)
}

val projectVersion = version.toString()
tasks.jar {
    manifest.attributes(
        mapOf(
            "Specification-Version" to projectVersion,
            "Implementation-Version" to projectVersion,
        )
    )
}

tasks.distTar {
    compression = Compression.GZIP
    archiveExtension = "tar.gz"
}

application {
    mainClass = "org.spongepowered.configurate.tool.launcher.LauncherKt"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}
