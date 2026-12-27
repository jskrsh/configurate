import de.thetaphi.forbiddenapis.gradle.CheckForbiddenApis
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.accessors.dm.LibrariesForLibs

plugins {
    id("configurate.publishing-conventions")
    id("net.kyori.indra")
    id("net.kyori.indra.checkstyle")
    id("net.ltgt.errorprone")
    id("de.thetaphi.forbiddenapis")
    id("configurate.spotless-conventions")
    id("configurate.api-diff-conventions")
    pmd
}

val libs = the<LibrariesForLibs>()
val rootDirectory = isolated.rootProject.projectDirectory

configurations.configureEach {
    resolutionStrategy {
        failOnDynamicVersions()
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        disableWarningsInGeneratedCode = true
        disable("CanIgnoreReturnValueSuggester")
    }
    options.compilerArgs.add("-Xlint:-processing,-exports")
}

tasks.withType<Javadoc>().configureEach {
    enabled = false
}
tasks.named("javadocJar") {
    enabled = false
}
val javaComponent = components["java"] as AdhocComponentWithVariants
javaComponent.withVariantsFromConfiguration(configurations["javadocElements"]) {
    skip()
}

dependencies {
    // error-prone compiler
    compileOnlyApi(libs.errorprone.annotations)
    errorprone(libs.errorprone)

    // Testing
    testImplementation(libs.assertj.core)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.api)
    testRuntimeOnly(libs.junit.engine)
    testRuntimeOnly(libs.junit.launcher)
}

configurations.runtimeClasspath {
    shouldResolveConsistentlyWith(configurations.compileClasspath.get())
}

base {
    archivesName = "configurate-$name"
}

val moduleName = if (name == "core") "$group" else "$group.${name.replace('-', '.')}"
if (file("src/main/java/module-info.java").exists()) {
    val addReads = "$moduleName=ALL-UNNAMED"
    tasks.compileJava {
        options.compilerArgs.addAll(listOf("--add-reads", addReads))
    }
} else {
    tasks.jar {
        manifest.attributes["Automatic-Module-Name"] = moduleName
    }
}

// Configure target versions
indra {
    javaVersions {
        target(21)
        minimumToolchain(25)
        testWith(21, 25)
    }
}

sourceSets.configureEach {
    tasks.named<Pmd>(getTaskName("pmd", null)) {
        val platformClasses = javaLauncher.map { it.metadata.installationPath.file("lib/jrt-fs.jar") }
        classpath = output + compileClasspath + files(platformClasses)
    }
}

// Forbidden API validation
forbiddenApis {
    bundledSignatures = mutableSetOf("jdk-unsafe", "jdk-deprecated")
    failOnMissingClasses = false
}

val forbiddenApisTarget = indra.javaVersions().target()
tasks.withType<CheckForbiddenApis>().configureEach {
    targetCompatibility = forbiddenApisTarget.get().toString()
}

// Checkstyle (based on Sponge config)
dependencies {
    checkstyle(libs.stylecheck)
}

indra.checkstyle(libs.versions.checkstyle.get())

pmd {
    isConsoleOutput = true
    incrementalAnalysis = true
    ruleSetConfig = resources.text.fromFile(rootDirectory.file(".pmd/rules.xml"))
    toolVersion = libs.versions.pmd.get()
}
