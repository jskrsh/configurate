plugins {
    jacoco
    id("org.spongepowered.configurate.build.component")
    eclipse
}

description = """
A simple configuration library for Java applications that can handle a variety of formats and
provides a node-based data structure able to handle a wide variety of configuration schemas
""".replace('\n', ' ')

configurate.useAutoValue()
dependencies {
    api(libs.geantyref)
    api(libs.option)
    testImplementation(libs.checkerQual)
    compileOnlyApi(libs.checkerQual)
    testImplementation(libs.guava)
}

tasks.jar {
    manifest.attributes["Automatic-Module-Name"] = "${project.group}.configurate"
}

tasks.test {
    finalizedBy(tasks.jacocoTestReport)
}
tasks.jacocoTestReport {
    dependsOn(tasks.test)
}

fun SourceSet.includeVersionedSources(vararg versions: Int) {
    val baseDirectory = layout.projectDirectory.dir("src/$name/java").asFile
    val versionedDirectories = versions.map { layout.projectDirectory.dir("src/$name/java$it").asFile }
    val overriddenPaths = versionedDirectories
        .flatMap { directory -> fileTree(directory).map { it.relativeTo(directory).invariantSeparatorsPath } }
        .toSet()

    java.srcDirs(*versionedDirectories.toTypedArray())
    java.exclude { element -> element.file.startsWith(baseDirectory) && element.relativePath.pathString in overriddenPaths }
}

sourceSets {
    main {
        includeVersionedSources(10, 16)
    }
    test {
        includeVersionedSources(16)
    }
}
